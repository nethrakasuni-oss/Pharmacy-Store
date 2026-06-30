package com.pharmacy.pharmacy.Entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.EqualsAndHashCode; // Important for bidirectional relationships

import java.math.BigDecimal;

@Entity
@Table(name = "order_items") // Use plural for table name
@Data
@NoArgsConstructor
@EqualsAndHashCode(exclude = "order") // Prevent infinite loops in toString/equals/hashCode
public class OrderItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id; // Item ID is typically Long

    @ManyToOne(fetch = FetchType.LAZY) // Many items belong to one order
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @ManyToOne(fetch = FetchType.EAGER) // Load product details when fetching the item
    @JoinColumn(name = "product_id", nullable = false)
    private Product product; // Link to the Product entity

    @Column(nullable = false)
    private int quantity; // Quantity of this product ordered

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal priceAtPurchase; // Price of the product when the order was placed

    // Constructor to easily create items
    public OrderItem(Order order, Product product, int quantity) {
        this.order = order;
        this.product = product;
        this.quantity = quantity;
        // Capture the product's price at the time of order creation
        this.priceAtPurchase = (product != null && product.getPrice() != null) ? product.getPrice() : BigDecimal.ZERO;
    }
}