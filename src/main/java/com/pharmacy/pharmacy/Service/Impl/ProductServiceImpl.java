package com.pharmacy.pharmacy.Service.Impl;

import com.pharmacy.pharmacy.Entity.Product;
import com.pharmacy.pharmacy.Entity.Enums.ProductStatus;
import com.pharmacy.pharmacy.Repository.ProductRepository;
import com.pharmacy.pharmacy.Service.ProductService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Service
public class ProductServiceImpl implements ProductService {

    private static final Logger logger = LoggerFactory.getLogger(ProductServiceImpl.class);
    private final ProductRepository productRepository;

    @Autowired
    public ProductServiceImpl(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    @Transactional
    public Product saveProduct(Product product) {
        if (product == null) {
            throw new IllegalArgumentException("Product cannot be null");
        }
        if (product.getProductId() == null && product.getStatus() == null) {
            product.setStatus(ProductStatus.ACTIVE);
        }
        logger.info("Saving/Updating product with ID: {}", product.getProductId());
        return productRepository.save(product);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Product> getProductById(Long productId) {
        if (productId == null || productId <= 0) {
            logger.warn("Attempted to get product with invalid ID: {}", productId);
            return Optional.empty();
        }
        return productRepository.findById(productId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Product> getAllProducts() {
        // Filter to return only ACTIVE products
        return productRepository.findAll().stream()
                .filter(p -> p.getStatus() == ProductStatus.ACTIVE)
                .collect(Collectors.toList());
    }

    @Override
    @Transactional
    public void deleteProduct(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> {
                    logger.warn("Attempted to delete non-existent product with ID: {}", productId);
                    return new RuntimeException("Product not found with id: " + productId);
                });

        // --- SOFT DELETE LOGIC (The stable and safe way) ---
        product.setStatus(ProductStatus.DISCONTINUED);
        productRepository.save(product);
        // --- END SOFT DELETE LOGIC ---

        logger.info("Marked product with ID {} as {} (Soft Delete)", productId, product.getStatus());
    }

    @Override
    @Transactional(readOnly = true)
    public List<Product> searchProductsByName(String keyword) {
        if (keyword == null || keyword.isBlank()) {
            return List.of();
        }
        logger.info("Searching active products by name containing: {}", keyword);
        return productRepository.findByNameContainingIgnoreCase(keyword).stream()
                .filter(p -> p.getStatus() == ProductStatus.ACTIVE)
                .collect(Collectors.toList());
    }
}