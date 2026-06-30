package com.pharmacy.pharmacy.Service;

import com.pharmacy.pharmacy.Entity.ProductReview;
import com.pharmacy.pharmacy.Entity.User;
import org.springframework.security.access.AccessDeniedException; // Import if using Spring Security exceptions

import java.util.List;
import java.util.Optional; // Import Optional

public interface ProductReviewService {

    List<ProductReview> getReviewsForProduct(Long productId);

    ProductReview addReview(Long productId, User user, int rating, String comment);

    // *** NEW METHODS ***

    /**
     * Updates an existing review if the user owns it.
     *
     * @param reviewId    The ID of the review to update.
     * @param userId      The ID of the user attempting the update (for authorization).
     * @param newRating   The updated star rating (1-5).
     * @param newComment  The updated comment text (can be null/empty).
     * @return The updated ProductReview.
     * @throws RuntimeException       If the review is not found.
     * @throws AccessDeniedException  If the user does not own the review.
     * @throws IllegalArgumentException If the rating is invalid.
     */
    ProductReview updateReview(Long reviewId, Integer userId, int newRating, String newComment);

    /**
     * Deletes a review if the user owns it.
     *
     * @param reviewId The ID of the review to delete.
     * @param userId   The ID of the user attempting the deletion (for authorization).
     * @throws RuntimeException      If the review is not found.
     * @throws AccessDeniedException If the user does not own the review.
     */
    void deleteReview(Long reviewId, Integer userId);

    /**
     * Finds a single review by its ID. (Helper for edit form)
     *
     * @param reviewId The ID of the review.
     * @return Optional containing the review if found.
     */
    Optional<ProductReview> findReviewById(Long reviewId); // Added helper

}