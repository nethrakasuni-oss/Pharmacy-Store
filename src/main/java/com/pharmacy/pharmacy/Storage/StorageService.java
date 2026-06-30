package com.pharmacy.pharmacy.Storage;

import org.springframework.core.io.Resource;
import org.springframework.web.multipart.MultipartFile;

import java.nio.file.Path;
import java.util.stream.Stream;

public interface StorageService {
    /**
     * Initializes the storage directory.
     */
    void init();

    /**
     * Stores a file and returns its generated, safe filename.
     * @param file The file to store.
     * @return The unique filename under which the file was stored.
     */
    String storeAndGetFilename(MultipartFile file);

    /**
     * Loads all stored filenames.
     * @return A stream of paths.
     */
    Stream<Path> loadAll();

    /**
     * Loads a specific file path by filename.
     * @param filename The name of the file.
     * @return The path to the file.
     */
    Path load(String filename);

    /**
     * Loads a file as a Spring Resource.
     * @param filename The name of the file.
     * @return The file as a Resource.
     */
    Resource loadAsResource(String filename);

    /**
     * Deletes a specific file by filename.
     * @param filename The name of the file to delete.
     * @return true if successful, false otherwise.
     */
    boolean delete(String filename);

    /**
     * Deletes all files in the storage directory. Use with caution!
     */
    void deleteAll();
}