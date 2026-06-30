package com.pharmacy.pharmacy.Entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "product_reviews") // Name of the new table
@Data
@NoArgsConstructor
public class ProductReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY) // Many reviews belong to one product
    @JoinColumn(name = "product_id", nullable = false)
    private Product product; // Link to the Product table

    @ManyToOne(fetch = FetchType.LAZY) // Many reviews can be written by one user
    @JoinColumn(name = "user_id", nullable = false)
    private User user; // Link to the User table (reviewer)

    @Column(nullable = false)
    private int rating; // e.g., 1 to 5 stars ⭐

    @Lob // Allows for longer text
    @Column
    private String comment; // The actual review text

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime reviewDate;

    // Constructor for convenience
    public ProductReview(Product product, User user, int rating, String comment) {
        this.product = product;
        this.user = user;
        this.rating = rating;
        this.comment = comment;
    }
}