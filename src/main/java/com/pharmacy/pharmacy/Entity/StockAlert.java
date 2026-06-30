package com.pharmacy.pharmacy.Entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "stock_alerts")
@Data
@NoArgsConstructor
public class StockAlert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Link to the out-of-stock Product
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(nullable = false)
    private String message; // e.g., "Product X is out of stock."

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime alertDate;

    // Status: To track if the pharmacist has seen/resolved the alert
    @Column(nullable = false)
    private boolean isAcknowledged = false;

    // Constructor for easy creation
    public StockAlert(Product product, String message) {
        this.product = product;
        this.message = message;
    }
}