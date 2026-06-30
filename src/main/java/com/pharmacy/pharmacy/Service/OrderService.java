package com.pharmacy.pharmacy.Service;

import com.pharmacy.pharmacy.Entity.Enums.OrderStatus;
import com.pharmacy.pharmacy.Entity.Enums.PaymentMethod;
import com.pharmacy.pharmacy.Entity.Order;
import com.pharmacy.pharmacy.Entity.User;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

public interface OrderService {

    // Updated: No longer handles prescription file
    Order placeOrder(User user,
                     PaymentMethod paymentMethod,
                     String shippingAddress,
                     String phoneNumber);

    // New method for the second step
    Order addPrescriptionToOrder(Long orderId, MultipartFile prescriptionFile);

    List<Order> findOrdersByUser(User user);

    List<Order> findOrdersByStatus(OrderStatus status);

    Optional<Order> findOrderById(Long orderId);

    Order updateOrderStatus(Long orderId, OrderStatus newStatus);

    void deleteCompletedOrder(Long orderId, User user);

    Order approveOrder(Long orderId);
}
