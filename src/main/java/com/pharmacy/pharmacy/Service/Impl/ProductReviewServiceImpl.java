package com.pharmacy.pharmacy.Service.Impl;

import com.pharmacy.pharmacy.Entity.Product;
import com.pharmacy.pharmacy.Entity.ProductReview;
import com.pharmacy.pharmacy.Entity.User;
import com.pharmacy.pharmacy.Repository.ProductRepository;
import com.pharmacy.pharmacy.Repository.ProductReviewRepository;
import com.pharmacy.pharmacy.Service.ProductReviewService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;

@Service
@Transactional // Apply transaction management
public class ProductReviewServiceImpl implements ProductReviewService {

    private static final Logger logger = LoggerFactory.getLogger(ProductReviewServiceImpl.class);

    @Autowired
    private ProductReviewRepository reviewRepository;

    @Autowired
    private ProductRepository productRepository; // To fetch the Product

    // No need for UserRepository directly if we pass the User object

    @Override
    @Transactional(readOnly = true) // Read-only for fetching data
    public List<ProductReview> getReviewsForProduct(Long productId) {
        if (productId == null || productId <= 0) {
            logger.warn("Attempted to fetch reviews for invalid productId: {}", productId);
            return List.of(); // Return empty list for invalid ID
        }
        // Use the repository method that finds by ID directly
        return reviewRepository.findByProductProductIdOrderByReviewDateDesc(productId); // NEW - Correct
    }

    @Override
    public ProductReview addReview(Long productId, User user, int rating, String comment) {
        // --- Input Validation ---
        if (user == null) {
            throw new IllegalArgumentException("User cannot be null when adding a review.");
        }
        if (productId == null || productId <= 0) {
            throw new IllegalArgumentException("Invalid Product ID provided.");
        }
        if (rating < 1 || rating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5 stars.");
        }
        // Optional: Check if comment is too long if you have database limits

        // --- Fetch Associated Product ---
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found with ID: " + productId));

        // --- Create and Save Review ---
        ProductReview review = new ProductReview(product, user, rating, comment);
        ProductReview savedReview = reviewRepository.save(review);

        logger.info("Review (ID: {}) added for Product ID: {} by User ID: {}", savedReview.getId(), productId, user.getId());
        return savedReview;
    }

    @Override
    public ProductReview updateReview(Long reviewId, Integer userId, int newRating, String newComment) {
        if (reviewId == null || userId == null) {
            throw new IllegalArgumentException("Review ID and User ID must not be null for update.");
        }
        if (newRating < 1 || newRating > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5 stars.");
        }

        ProductReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new RuntimeException("Review not found with ID: " + reviewId));

        // Authorization Check: Does the user own this review?
        if (review.getUser() == null || !review.getUser().getId().equals(userId)) {
            logger.warn("User ID {} attempted to update review ID {} owned by user ID {}", userId, reviewId, review.getUser() != null ? review.getUser().getId() : "null");
            throw new AccessDeniedException("You do not have permission to edit this review.");
            // Or use: throw new RuntimeException("You do not have permission to edit this review.");
        }

        // Update fields
        review.setRating(newRating);
        review.setComment(newComment); // Update comment (can be null or empty)
        // reviewDate is not typically updated on edit

        ProductReview updatedReview = reviewRepository.save(review);
        logger.info("Review ID {} updated by User ID {}", reviewId, userId);
        return updatedReview;
    }

    @Override
    public void deleteReview(Long reviewId, Integer userId) {
        if (reviewId == null || userId == null) {
            throw new IllegalArgumentException("Review ID and User ID must not be null for deletion.");
        }

        ProductReview review = reviewRepository.findById(reviewId)
                .orElseThrow(() -> new RuntimeException("Review not found with ID: " + reviewId));

        // Authorization Check
        if (review.getUser() == null || !review.getUser().getId().equals(userId)) {
            logger.warn("User ID {} attempted to delete review ID {} owned by user ID {}", userId, reviewId, review.getUser() != null ? review.getUser().getId() : "null");
            throw new AccessDeniedException("You do not have permission to delete this review.");
            // Or use: throw new RuntimeException("You do not have permission to delete this review.");
        }

        // Get product ID *before* deleting for potential redirect
        Long productId = review.getProduct() != null ? review.getProduct().getProductId() : null;

        reviewRepository.delete(review);
        logger.info("Review ID {} deleted by User ID {}", reviewId, userId);

        // We don't return anything, but the controller needs the productId for redirect
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProductReview> findReviewById(Long reviewId) {
        return reviewRepository.findById(reviewId);
    }
}