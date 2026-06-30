package com.pharmacy.pharmacy.Entity;

import com.pharmacy.pharmacy.Entity.Enums.ProductStatus;
import jakarta.persistence.*;
import lombok.*;
import java.math.BigDecimal;

@Entity
@Table(name = "products")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "productId")
    private Long productId;

    @Column(name = "Pname", nullable = false)
    private String name;

    @Column(name = "Description")
    private String description;

    @Column(name = "price", nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(name = "Quantity", nullable = false)
    private Integer quantity;

    // --- REMOVED ---
    // @Column(name = "Category")
    // private String category;

    // --- CHANGED BACK ---
    // Stores the filename (or relative path) of the image on the server
    @Column(name = "imageUrl") // Can be null if no image uploaded
    private String imageUrl;

    // --- REMOVED ---
    // @Column(name = "requiresPrescription",nullable = false)
    // private Boolean requiresPrescription = false;

    @Enumerated(EnumType.STRING)
    private ProductStatus status = ProductStatus.ACTIVE;
}