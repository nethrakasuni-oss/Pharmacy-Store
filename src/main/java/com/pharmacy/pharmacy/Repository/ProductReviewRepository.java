package com.pharmacy.pharmacy.Repository;

import com.pharmacy.pharmacy.Entity.Product;
import com.pharmacy.pharmacy.Entity.ProductReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {

    // Find all reviews for a specific product, ordered by date (newest first)
    // *** Use this method in your service to get reviews ***
    List<ProductReview> findByProductOrderByReviewDateDesc(Product product);

    // Or find by Product ID directly if you prefer
    List<ProductReview> findByProductProductIdOrderByReviewDateDesc(Long productId);

}