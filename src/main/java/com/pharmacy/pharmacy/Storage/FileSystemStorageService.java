package com.pharmacy.pharmacy.Storage;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.core.io.UrlResource;
import org.springframework.stereotype.Service;
import org.springframework.util.FileSystemUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.net.MalformedURLException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.UUID;
import java.util.stream.Stream;

@Service
public class FileSystemStorageService implements StorageService {

    private static final Logger logger = LoggerFactory.getLogger(FileSystemStorageService.class);
    private final Path rootLocation;

    @Autowired
    public FileSystemStorageService(StorageProperties properties) {
        if (properties.getLocation().trim().isEmpty()) {
            throw new StorageException("File upload location cannot be empty.");
        }
        this.rootLocation = Paths.get(properties.getLocation()).toAbsolutePath().normalize();
        logger.info("Storage location initialized at: {}", this.rootLocation);
        this.init(); // Initialize directory on creation
    }

    @Override
    public void init() {
        try {
            Files.createDirectories(rootLocation);
            logger.info("Storage directory created/verified: {}", rootLocation);
        } catch (IOException e) {
            logger.error("Could not initialize storage directory {}", rootLocation, e);
            throw new StorageException("Could not initialize storage", e);
        }
    }

    @Override
    public String storeAndGetFilename(MultipartFile file) {
        try {
            if (file == null || file.isEmpty()) {
                throw new StorageException("Failed to store empty file.");
            }

            // Generate a safe, unique filename
            String originalFilename = file.getOriginalFilename();
            String fileExtension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            // Use UUID to prevent filename collisions and security issues
            String safeFilename = UUID.randomUUID().toString() + fileExtension;

            Path destinationFile = this.rootLocation.resolve(safeFilename).normalize().toAbsolutePath();

            // Security check: ensure file is stored within the root location
            if (!destinationFile.getParent().equals(this.rootLocation)) {
                logger.warn("Attempt to store file outside designated directory: {}", destinationFile);
                throw new StorageException("Cannot store file outside current directory.");
            }

            logger.info("Attempting to save file to: {}", destinationFile);
            try (InputStream inputStream = file.getInputStream()) {
                Files.copy(inputStream, destinationFile, StandardCopyOption.REPLACE_EXISTING);
                logger.info("Successfully stored file: {}", safeFilename);
            }
            return safeFilename;

        } catch (IOException e) {
            logger.error("Failed to store file: {}", file.getOriginalFilename(), e);
            throw new StorageException("Failed to store file.", e);
        }
    }

    @Override
    public Stream<Path> loadAll() {
        try {
            // Ensure directory exists before walking
            if (!Files.exists(rootLocation)) {
                logger.warn("Storage directory does not exist: {}", rootLocation);
                return Stream.empty(); // Return empty stream if dir doesn't exist
            }
            return Files.walk(this.rootLocation, 1) // maxDepth=1 to only list files in root
                    .filter(path -> !path.equals(this.rootLocation)) // Exclude the root dir itself
                    .map(this.rootLocation::relativize); // Get relative paths
        } catch (IOException e) {
            logger.error("Failed to read stored files from {}", rootLocation, e);
            throw new StorageException("Failed to read stored files", e);
        }
    }

    @Override
    public Path load(String filename) {
        if (filename == null || filename.isBlank()) {
            throw new StorageFileNotFoundException("Filename cannot be empty");
        }
        Path filePath = rootLocation.resolve(filename).normalize();
        // Basic security check against path traversal
        if (!filePath.startsWith(this.rootLocation)) {
            throw new StorageFileNotFoundException("Invalid filename (path traversal attempt detected): " + filename);
        }
        return filePath;
    }

    @Override
    public Resource loadAsResource(String filename) {
        try {
            Path file = load(filename);
            Resource resource = new UrlResource(file.toUri());
            if (resource.exists() && resource.isReadable()) {
                return resource;
            } else {
                logger.warn("Could not read file or file does not exist: {}", filename);
                throw new StorageFileNotFoundException("Could not read file: " + filename);
            }
        } catch (MalformedURLException e) {
            logger.error("Malformed URL for file: {}", filename, e);
            throw new StorageFileNotFoundException("Could not read file: " + filename, e);
        }
    }

    @Override
    public boolean delete(String filename) {
        if (filename == null || filename.isBlank()) {
            logger.warn("Attempted to delete file with null or blank name.");
            return false;
        }
        try {
            Path file = load(filename);
            boolean deleted = Files.deleteIfExists(file);
            if (deleted) {
                logger.info("Deleted file: {}", filename);
            } else {
                logger.warn("File not found for deletion: {}", filename);
            }
            return deleted;
        } catch (IOException e) {
            logger.error("Could not delete file: {}", filename, e);
            throw new StorageException("Could not delete file: " + filename, e);
        } catch (StorageFileNotFoundException e) {
            logger.warn("File not found exception during delete attempt: {}", filename);
            return false; // File wasn't there to delete
        }
    }

    @Override
    public void deleteAll() {
        try {
            logger.warn("Deleting all files in storage directory: {}", rootLocation);
            // This method *can* fail, but might throw a RuntimeException
            // or the compiler isn't detecting its potential IOException path.
            FileSystemUtils.deleteRecursively(rootLocation.toFile());
            // Re-initialize the directory after deleting
            init();
        } catch (Exception e) { // Catch a broader Exception if needed, or rely on StorageException from init()
            // Log the error using the logger
            logger.error("Could not delete all files from {} due to: {}", rootLocation, e.getMessage(), e);
            // Optionally, rethrow as StorageException or handle differently
            // For simplicity, we can let runtime exceptions propagate if not caught here.
            // If init() throws StorageException, it will propagate.
            // If deleteRecursively throws an unexpected RuntimeException, it will propagate.
            // Consider if you need more specific handling here.
            throw new StorageException("Could not delete all files. Reason: " + e.getMessage(), e); // Rethrow as StorageException
        }
        // Removed the specific 'catch (IOException e)' block
    }
}