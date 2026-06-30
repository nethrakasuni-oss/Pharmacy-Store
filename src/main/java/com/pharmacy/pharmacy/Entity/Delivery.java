package com.pharmacy.pharmacy.Entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import java.time.LocalDateTime;

@Entity
@Table(name = "deliveries")
@Data
@NoArgsConstructor
public class Delivery {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // A delivery is for one specific order
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", referencedColumnName = "id", nullable = false, unique = true)
    private Order order;

    // The user assigned to deliver (can be null if unassigned)
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "delivery_person_id", referencedColumnName = "id")
    private User deliveryPerson; // This user should have the DELIVERY_PERSONAL role

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime assignedAt; // Timestamp when the pharmacist approved it

    // Constructor used by OrderService
    public Delivery(Order order) {
        this.order = order;
    }
}