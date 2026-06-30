package com.pharmacy.pharmacy.Service;

import com.pharmacy.pharmacy.Entity.Delivery;
import com.pharmacy.pharmacy.Entity.Enums.OrderStatus;
import com.pharmacy.pharmacy.Entity.User;
import java.util.List;

// Defines the contract for managing delivery assignments and status updates
public interface DeliveryService {


    List<Delivery> getDeliveryQueue();


    void updateDeliveryStatus(Long orderId, OrderStatus newStatus, User deliveryPerson);


    void assignOrderToDriver(Long orderId, User driver);

    void deleteCompletedDelivery(Long deliveryId, User deliveryPerson);



}