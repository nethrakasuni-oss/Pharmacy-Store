package com.pharmacy.pharmacy.Repository;

import com.pharmacy.pharmacy.Entity.Order;
import com.pharmacy.pharmacy.Entity.Enums.OrderStatus;
import com.pharmacy.pharmacy.Entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> { // ID is Long

    // Find orders for a specific user, ordered by date descending
    List<Order> findByUserOrderByOrderDateDesc(User user);

    // Find orders by status, ordered by date ascending (for processing queue)
    List<Order> findByStatusOrderByOrderDateAsc(OrderStatus status);
}