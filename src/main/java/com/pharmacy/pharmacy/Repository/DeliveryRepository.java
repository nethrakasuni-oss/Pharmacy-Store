package com.pharmacy.pharmacy.Repository;

import com.pharmacy.pharmacy.Entity.Delivery;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface DeliveryRepository extends JpaRepository<Delivery, Long> {

    // Finds all deliveries, and eagerly fetches the Order and User details
    // This was used for the delivery queue list
    @Query("""
        SELECT d FROM Delivery d
        JOIN FETCH d.order o
        JOIN FETCH o.user
        LEFT JOIN FETCH d.deliveryPerson
        ORDER BY d.assignedAt ASC
    """)
    List<Delivery> findAllWithOrderAndUser();



    Optional<Delivery> findByOrderId(Long orderId);
}