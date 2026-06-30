package com.pharmacy.pharmacy.Repository;

import com.pharmacy.pharmacy.Entity.OrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> { // ID is Long
    // Basic CRUD is usually sufficient as items are managed via the Order entity
}