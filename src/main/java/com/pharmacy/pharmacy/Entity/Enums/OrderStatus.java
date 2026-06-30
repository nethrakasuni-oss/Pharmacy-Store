package com.pharmacy.pharmacy.Entity.Enums;

public enum OrderStatus {
    PENDING_APPROVAL, // Initial state after checkout
    APPROVED,         // Pharmacist approved
    REJECTED,         // Pharmacist rejected
    PROCESSING,       // Order is being prepared (optional step)
    SHIPPED,          // Order sent for delivery (optional step)
    DELIVERED,        // Order received by customer (optional step)
    CANCELLED         // Order cancelled
}