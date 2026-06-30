package com.pharmacy.pharmacy.Service.Impl;

import com.pharmacy.pharmacy.Entity.*;
import com.pharmacy.pharmacy.Entity.Enums.OrderStatus;
import com.pharmacy.pharmacy.Entity.Enums.PaymentMethod;
import com.pharmacy.pharmacy.Repository.DeliveryRepository;
import com.pharmacy.pharmacy.Repository.OrderRepository;
import com.pharmacy.pharmacy.Repository.ProductRepository;
import com.pharmacy.pharmacy.Repository.StockAlertRepository;
import com.pharmacy.pharmacy.Service.CartService;
import com.pharmacy.pharmacy.Service.OrderService;
import com.pharmacy.pharmacy.Storage.StorageService;
import jakarta.transaction.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Service
@Transactional
public class OrderServiceImpl implements OrderService {

    private static final Logger logger = LoggerFactory.getLogger(OrderServiceImpl.class);

    @Autowired private OrderRepository orderRepository;
    @Autowired private CartService cartService;
    @Autowired private StorageService storageService;
    @Autowired private ProductRepository productRepository;
    @Autowired private StockAlertRepository stockAlertRepository;
    @Autowired private DeliveryRepository deliveryRepository;

    @Override
    public Order placeOrder(User user, PaymentMethod paymentMethod, String shippingAddress, String phoneNumber) {
        Cart cart = cartService.getCartForUser(user);
        Set<CartItem> cartItems = cart.getItems();

        if (cartItems == null || cartItems.isEmpty()) {
            throw new RuntimeException("Cannot place an order with an empty cart.");
        }

        if (paymentMethod == null || shippingAddress == null || shippingAddress.isBlank() || phoneNumber == null || phoneNumber.isBlank()) {
            throw new IllegalArgumentException("Payment method, shipping address, and phone number are required.");
        }

        BigDecimal totalOrderPrice = BigDecimal.ZERO;
        for (CartItem item : cartItems) {
            Product product = item.getProduct();
            if (product == null) throw new RuntimeException("Cart contains an invalid product.");

            if (product.getQuantity() < item.getQuantity()) {
                throw new RuntimeException("Not enough stock for " + product.getName());
            }
            totalOrderPrice = totalOrderPrice.add(product.getPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
        }

        Order order = new Order();
        order.setUser(user);
        order.setTotalPrice(totalOrderPrice);
        order.setStatus(OrderStatus.PENDING_APPROVAL); // Still needs pharmacist approval
        order.setPaymentMethod(paymentMethod);
        order.setShippingAddress(shippingAddress);
        order.setPhoneNumber(phoneNumber);

        for (CartItem cartItem : cartItems) {
            Product product = cartItem.getProduct();
            OrderItem orderItem = new OrderItem(order, product, cartItem.getQuantity());
            order.addItem(orderItem);

            int newStock = product.getQuantity() - cartItem.getQuantity();
            if (newStock <= 0) {
                if (stockAlertRepository.findByProductProductIdAndIsAcknowledgedFalse(product.getProductId()).isEmpty()) {
                    StockAlert alert = new StockAlert(product, product.getName() + " is now Out of Stock.");
                    stockAlertRepository.save(alert);
                }
            }
            product.setQuantity(newStock);
            productRepository.save(product);
        }

        Order savedOrder = orderRepository.save(order);
        cartService.clearCart(user);

        return savedOrder;
    }

    @Override
    public Order addPrescriptionToOrder(Long orderId, MultipartFile prescriptionFile) {
        if (prescriptionFile == null || prescriptionFile.isEmpty()) {
            throw new IllegalArgumentException("Prescription file cannot be empty.");
        }

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new RuntimeException("Order not found with ID: " + orderId));

        try {
            String filename = storageService.storeAndGetFilename(prescriptionFile);
            order.setPrescriptionFilename(filename);
            logger.info("Stored prescription file {} for order {}", filename, orderId);
        } catch (Exception e) {
            logger.error("Failed to store prescription file for order {}", orderId, e);
            throw new RuntimeException("Failed to store uploaded prescription file: " + e.getMessage());
        }

        return orderRepository.save(order);
    }

    @Override
    public List<Order> findOrdersByUser(User user) {
        if (user == null) return List.of();
        return orderRepository.findByUserOrderByOrderDateDesc(user);
    }

    @Override
    public List<Order> findOrdersByStatus(OrderStatus status) {
        if (status == null) return List.of();
        return orderRepository.findByStatusOrderByOrderDateAsc(status);
    }

    @Override
    public Optional<Order> findOrderById(Long orderId) {
        if (orderId == null || orderId <= 0) return Optional.empty();
        return orderRepository.findById(orderId);
    }

    @Override
    public Order updateOrderStatus(Long orderId, OrderStatus newStatus) {
        Order order = findOrderById(orderId).orElseThrow(() -> new RuntimeException("Order not found."));
        if (order.getStatus() == newStatus) return order;

        if (newStatus == OrderStatus.REJECTED && order.getStatus() != OrderStatus.REJECTED) {
            restoreStockForOrder(order);
        }

        order.setStatus(newStatus);
        return orderRepository.save(order);
    }

    @Override
    @Transactional
    public Order approveOrder(Long orderId) {
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new RuntimeException("Order not found."));
        if (order.getStatus() != OrderStatus.PENDING_APPROVAL) {
            throw new IllegalStateException("Order is not pending approval.");
        }

        order.setStatus(OrderStatus.APPROVED);
        Order savedOrder = orderRepository.save(order);

        Delivery delivery = new Delivery(savedOrder);
        deliveryRepository.save(delivery);

        return savedOrder;
    }

    private void restoreStockForOrder(Order order) {
        if (order.getItems() != null) {
            for (OrderItem item : order.getItems()) {
                productRepository.findById(item.getProduct().getProductId()).ifPresent(p -> {
                    p.setQuantity(p.getQuantity() + item.getQuantity());
                    productRepository.save(p);
                });
            }
        }
    }

    @Override
    public void deleteCompletedOrder(Long orderId, User user) {
        Order order = orderRepository.findById(orderId).orElseThrow(() -> new RuntimeException("Order not found."));
        if (!order.getUser().getId().equals(user.getId())) {
            throw new AccessDeniedException("You do not have permission to delete this order.");
        }
        if (order.getStatus() != OrderStatus.DELIVERED) {
            throw new IllegalStateException("Cannot delete an order that has not been delivered.");
        }

        deliveryRepository.findByOrderId(orderId).ifPresent(delivery -> deliveryRepository.delete(delivery));
        orderRepository.delete(order);
    }
}
