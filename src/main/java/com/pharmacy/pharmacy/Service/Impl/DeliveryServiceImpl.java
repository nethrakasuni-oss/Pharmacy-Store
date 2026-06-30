package com.pharmacy.pharmacy.Service.Impl;

import com.pharmacy.pharmacy.Entity.Delivery;
import com.pharmacy.pharmacy.Entity.Enums.OrderStatus;
import com.pharmacy.pharmacy.Entity.Enums.Role;
import com.pharmacy.pharmacy.Entity.Order;
import com.pharmacy.pharmacy.Entity.User;
import com.pharmacy.pharmacy.Repository.DeliveryRepository;
import com.pharmacy.pharmacy.Service.DeliveryService;
import com.pharmacy.pharmacy.Service.OrderService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

// Service implementation for managing delivery operations
@Service
@Transactional
public class DeliveryServiceImpl implements DeliveryService {

    private static final Logger logger = LoggerFactory.getLogger(DeliveryServiceImpl.class);

    @Autowired
    private DeliveryRepository deliveryRepository;

    @Autowired
    private OrderService orderService;

    // Retrieves the list of all deliveries for the queue
    @Override
    @Transactional(readOnly = true)
    public List<Delivery> getDeliveryQueue() {

        return deliveryRepository.findAllWithOrderAndUser();
    }

    // Updates the status of an order
    @Override
    public void updateDeliveryStatus(Long orderId, OrderStatus newStatus, User deliveryPerson) {

        if (deliveryPerson == null || deliveryPerson.getId() == null) {

            throw new RuntimeException("User must be logged in to update status.");

        }


        if (newStatus != OrderStatus.PROCESSING &&
                newStatus != OrderStatus.SHIPPED &&
                newStatus != OrderStatus.DELIVERED) {
            throw new IllegalArgumentException("Invalid status update for delivery personnel: " + newStatus);
        }




        orderService.findOrderById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found with ID: " + orderId));






        orderService.updateOrderStatus(orderId, newStatus);
        logger.info("Order {} status updated to {} by user {}", orderId, newStatus, deliveryPerson.getUsername());
    }


    // Assigns an order to a specific delivery driver
    @Override
    public void assignOrderToDriver(Long orderId, User driver) {

        if (driver == null || driver.getRole() != Role.DELIVERY_PERSONAL) {
            throw new AccessDeniedException("Only delivery personnel can assign orders.");
        }


        Delivery delivery = deliveryRepository.findByOrderId(orderId)
                .orElseThrow(() -> new RuntimeException("Delivery record not found for Order ID: " + orderId));


        if (delivery.getDeliveryPerson() != null) {

            if (delivery.getDeliveryPerson().getId().equals(driver.getId())) {
                logger.warn("User {} trying to re-assign order {} which is already theirs.", driver.getUsername(), orderId);

                return;
            }

            throw new IllegalStateException("This order is already assigned to another driver.");
        }


        delivery.setDeliveryPerson(driver);
        deliveryRepository.save(delivery);
        logger.info("Order {} has been manually assigned to driver {}", orderId, driver.getUsername());
    }

    // Deletes a delivery record only if it is completed
    @Override
    public void deleteCompletedDelivery(Long deliveryId, User deliveryPerson) {

        if (deliveryPerson == null || deliveryPerson.getId() == null) {
            throw new AccessDeniedException("Authentication required to delete delivery records.");
        }



        Delivery delivery = deliveryRepository.findById(deliveryId)
                .orElseThrow(() -> new RuntimeException("Delivery record not found with ID: " + deliveryId));


        Order order = delivery.getOrder();
        if (order == null) {

            order = orderService.findOrderById(delivery.getOrder().getId())
                    .orElseThrow(() -> new RuntimeException("Associated order not found for delivery ID: " + deliveryId));
        }




        if (delivery.getDeliveryPerson() == null || !delivery.getDeliveryPerson().getId().equals(deliveryPerson.getId())) {
            logger.warn("User {} attempted to delete unassigned/differently assigned delivery record {}",
                    deliveryPerson.getUsername(), deliveryId);
            throw new AccessDeniedException("You are not assigned to delete this delivery record.");
        }


        if (order.getStatus() != OrderStatus.DELIVERED) {
            logger.warn("Attempted to delete delivery record {} for order with status {}, not DELIVERED.",
                    deliveryId, order.getStatus());
            throw new IllegalStateException("Cannot delete delivery record: Order status must be DELIVERED.");
        }


        deliveryRepository.delete(delivery);
        logger.info("Completed delivery record {} deleted by assigned user {}", deliveryId, deliveryPerson.getUsername());
    }


}