package com.pharmacy.pharmacy.Controller;

import com.pharmacy.pharmacy.Entity.ProductReview; // Import ProductReview
import com.pharmacy.pharmacy.Entity.User;
import com.pharmacy.pharmacy.Service.ProductReviewService;
import com.pharmacy.pharmacy.Service.UserService; // To get the user object
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException; // Import if using Spring Security exceptions
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model; // Import Model
import org.springframework.web.bind.annotation.GetMapping; // Import GetMapping
import org.springframework.web.bind.annotation.PathVariable; // Import PathVariable
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.Optional; // Import Optional

@Controller
@RequestMapping("/reviews") // Base path for review actions
public class ProductReviewController {

    private static final Logger logger = LoggerFactory.getLogger(ProductReviewController.class);

    @Autowired
    private ProductReviewService reviewService;

    @Autowired
    private UserService userService; // To fetch the User entity

    // Helper method to get current user from session
    private User getCurrentUser(HttpSession session) {
        Object userIdAttribute = session.getAttribute("loggedInUserId");
        if (userIdAttribute == null || !(userIdAttribute instanceof Integer)) {
            throw new RuntimeException("User not authenticated or session invalid.");
        }
        Integer userId = (Integer) userIdAttribute;
        return userService.findUserById(userId)
                .orElseThrow(() -> new RuntimeException("Logged-in user (ID: " + userId + ") not found in database."));
    }

    // --- Add Review ---
    @PostMapping("/add")
    public String addReview(@RequestParam("productId") Long productId,
                            @RequestParam("rating") int rating,
                            @RequestParam(value = "comment", required = false) String comment, // Comment is optional
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {

        User currentUser;
        try {
            currentUser = getCurrentUser(session);
        } catch (RuntimeException e) {
            logger.warn("Attempt to add review without being logged in: {}", e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Please log in to submit a review.");
            // Redirect to login, maybe pass the product ID so they can come back?
            // For simplicity, just redirecting to login for now.
            return "redirect:/login";
        }

        try {
            reviewService.addReview(productId, currentUser, rating, comment);
            redirectAttributes.addFlashAttribute("successMessage", "Thank you! Your review has been submitted.");
        } catch (RuntimeException e) { // Catch RuntimeException (includes IllegalArgumentException)
            logger.warn("Failed to add review for product {} by user {}: {}", productId, currentUser.getUsername(), e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Could not submit review: " + e.getMessage());
        } catch (Exception e) { // Catch other unexpected, checked exceptions
            logger.error("Unexpected error submitting review for product {} by user {}: {}", productId, currentUser.getUsername(), e.getMessage(), e);
            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred.");
        }

        // Redirect back to the specific product's detail page
        return "redirect:/products/detail/" + productId;
    }

    // --- Show Edit Review Form (GET) ---
    @GetMapping("/edit/{reviewId}")
    public String showEditReviewForm(@PathVariable Long reviewId, Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        User currentUser;
        try {
            currentUser = getCurrentUser(session);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please log in to edit reviews.");
            return "redirect:/login";
        }

        Optional<ProductReview> reviewOpt = reviewService.findReviewById(reviewId);

        if (reviewOpt.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Review not found.");
            // Redirect somewhere sensible, maybe user's profile or product list
            return "redirect:/products/list";
        }

        ProductReview review = reviewOpt.get();

        // Authorization Check
        if (review.getUser() == null || !review.getUser().getId().equals(currentUser.getId())) {
            redirectAttributes.addFlashAttribute("errorMessage", "You can only edit your own reviews.");
            // Redirect back to product detail page
            Long productId = review.getProduct() != null ? review.getProduct().getProductId() : null;
            return productId != null ? "redirect:/products/detail/" + productId : "redirect:/products/list";
        }

        model.addAttribute("review", review);
        // Add product ID to model if needed for cancel button link
        model.addAttribute("productId", review.getProduct() != null ? review.getProduct().getProductId() : null);
        return "review/edit-form"; // Path to your new edit review template
    }

    // --- Handle Review Update (POST) ---
    @PostMapping("/update")
    public String updateReview(@RequestParam("reviewId") Long reviewId,
                               @RequestParam("rating") int rating,
                               @RequestParam(value = "comment", required = false) String comment,
                               @RequestParam("productId") Long productId, // Get productId for redirect
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {
        User currentUser;
        try {
            currentUser = getCurrentUser(session);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Authentication error. Please log in again.");
            return "redirect:/login";
        }

        // Determine redirect target (fallback if productId is missing somehow)
        String redirectUrl = (productId != null) ? "/products/detail/" + productId : "/products/list";

        try {
            reviewService.updateReview(reviewId, currentUser.getId(), rating, comment);
            redirectAttributes.addFlashAttribute("successMessage", "Review updated successfully!");
        } catch (RuntimeException e) { // Catch RuntimeException (covers IllegalArgumentException and AccessDeniedException)
            logger.warn("Failed to update review {} by user {}: {}", reviewId, currentUser.getUsername(), e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Could not update review: " + e.getMessage());
            // Redirect back to edit form on error
            redirectUrl = "/reviews/edit/" + reviewId;
        } catch (Exception e) { // Catch other unexpected errors
            logger.error("Unexpected error updating review {} by user {}: {}", reviewId, currentUser.getUsername(), e.getMessage(), e);
            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred during update.");
            redirectUrl = "/reviews/edit/" + reviewId;
        }

        return "redirect:" + redirectUrl;
    }

    // --- Handle Review Deletion (POST) ---
    @PostMapping("/delete")
    public String deleteReview(@RequestParam("reviewId") Long reviewId,
                               @RequestParam("productId") Long productId, // Get productId for redirect
                               HttpSession session,
                               RedirectAttributes redirectAttributes) {

        User currentUser;
        try {
            currentUser = getCurrentUser(session);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Authentication error. Please log in again.");
            return "redirect:/login";
        }

        // Determine redirect target (fallback if productId is missing somehow)
        String redirectUrl = (productId != null) ? "/products/detail/" + productId : "/products/list";

        try {
            reviewService.deleteReview(reviewId, currentUser.getId());
            redirectAttributes.addFlashAttribute("successMessage", "Review deleted successfully.");
        } catch (RuntimeException e) { // Catch RuntimeException (covers AccessDeniedException)
            logger.warn("Failed to delete review {} by user {}: {}", reviewId, currentUser.getUsername(), e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Could not delete review: " + e.getMessage());
        } catch (Exception e) { // Catch other unexpected errors
            logger.error("Unexpected error deleting review {} by user {}: {}", reviewId, currentUser.getUsername(), e.getMessage(), e);
            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred during deletion.");
        }

        return "redirect:" + redirectUrl;
    }
}