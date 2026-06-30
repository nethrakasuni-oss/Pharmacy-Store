package com.pharmacy.pharmacy.Controller;

import com.pharmacy.pharmacy.Entity.Enums.PaymentMethod;
import com.pharmacy.pharmacy.Entity.Order;
import com.pharmacy.pharmacy.Entity.User;
import com.pharmacy.pharmacy.Service.OrderService;
import com.pharmacy.pharmacy.Service.UserService;

import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;
import java.util.Optional;

// Manages order placement, history, and confirmation
@Controller
@RequestMapping("/orders")
public class OrderController {

    private static final Logger logger = LoggerFactory.getLogger(OrderController.class);

    @Autowired private OrderService orderService;
    @Autowired private UserService userService;

    // Retrieves the fresh User entity by looking for the ID stored in the session
    private User getCurrentUser(HttpSession session) {

        Object userIdAttribute = session.getAttribute("loggedInUserId");

        if (userIdAttribute == null || !(userIdAttribute instanceof Integer)) {

            throw new RuntimeException("User not authenticated or session data corrupted.");
        }

        Integer userId = (Integer) userIdAttribute;


        return userService.findUserById(userId)
                .orElseThrow(() -> new RuntimeException("Logged-in user (ID " + userId + ") is missing from database."));
    }


    // Handles the final submission from the checkout form to place the order
    @PostMapping("/place")
    public String placeOrder(
            @RequestParam("paymentMethod") PaymentMethod paymentMethod,
            @RequestParam("shippingAddress") String shippingAddress,
            @RequestParam("phoneNumber") String phoneNumber,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        User currentUser;
        try {
            currentUser = getCurrentUser(session);
        } catch (RuntimeException e) {
            logger.error("Cannot determine current user for placing order: {}", e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Please log in to place an order.");
            return "redirect:/login";
        }

        try {
            logger.info("Attempting to place order for user {} with payment method {}", currentUser.getId(), paymentMethod);


            if (paymentMethod == null) throw new IllegalArgumentException("Payment method is required.");
            if (shippingAddress == null || shippingAddress.isBlank()) throw new IllegalArgumentException("Shipping address is required.");
            if (phoneNumber == null || phoneNumber.isBlank()) throw new IllegalArgumentException("Phone number is required.");



            if (paymentMethod == PaymentMethod.ONLINE_CARD) {
                logger.info("Online Card payment selected (Simulation only).");
            }


            Order placedOrder = orderService.placeOrder(
                    currentUser,
                    paymentMethod,
                    shippingAddress,
                    phoneNumber
            );

            logger.info("Order {} placed successfully.", placedOrder.getId());
            redirectAttributes.addFlashAttribute("successMessage",
                    "Order placed successfully! Your order ID is " + placedOrder.getId() + ".");

            // Redirect to the new prescription upload page
            return "redirect:/orders/prescription/upload/" + placedOrder.getId();

        } catch (IllegalArgumentException e) {
            logger.warn("Order placement failed for user {} due to validation: {}", currentUser.getId(), e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Order failed: " + e.getMessage());
            return "redirect:/cart";
        } catch (RuntimeException e) {
            logger.error("Order placement failed for user {}: {}", currentUser.getId(), e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Order failed: " + e.getMessage());
            return "redirect:/cart";
        } catch (Exception e) {
            logger.error("Unexpected error during order placement for user {}: {}", currentUser.getId(), e.getMessage(), e);
            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred while placing the order.");
            return "redirect:/cart";
        }
    }

    // Show the new prescription upload form
    @GetMapping("/prescription/upload/{orderId}")
    public String showPrescriptionUploadForm(@PathVariable Long orderId, Model model) {
        model.addAttribute("orderId", orderId);
        return "order/upload-prescription"; // The new HTML file
    }

    // Handle the prescription upload
    @PostMapping("/prescription/upload")
    public String handlePrescriptionUpload(@RequestParam("orderId") Long orderId,
                                         @RequestParam("prescriptionFile") MultipartFile prescriptionFile,
                                         RedirectAttributes redirectAttributes) {
        try {
            orderService.addPrescriptionToOrder(orderId, prescriptionFile);
            redirectAttributes.addFlashAttribute("successMessage", "Prescription uploaded successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Prescription upload failed: " + e.getMessage());
            return "redirect:/orders/prescription/upload/" + orderId;
        }
        return "redirect:/orders/confirmation/" + orderId;
    }


    // Displays a confirmation page for a specific order
    @GetMapping("/confirmation/{orderId}")
    public String orderConfirmation(@PathVariable Long orderId, Model model, RedirectAttributes redirectAttributes, HttpSession session) {
        User currentUser;
        try { currentUser = getCurrentUser(session); } catch (RuntimeException e) { return "redirect:/login"; }

        Optional<Order> orderOpt = orderService.findOrderById(orderId);

        if (orderOpt.isEmpty()) {
            logger.warn("Attempt to view non-existent order confirmation: ID {}", orderId);
            redirectAttributes.addFlashAttribute("errorMessage", "Order not found.");
            return "redirect:/orders";
        }

        Order order = orderOpt.get();

        if (!order.getUser().getId().equals(currentUser.getId())) {
            logger.warn("User {} attempted to view order {} belonging to user {}", currentUser.getId(), orderId, order.getUser().getId());
            redirectAttributes.addFlashAttribute("errorMessage", "You do not have permission to view this order.");
            return "redirect:/orders";
        }

        model.addAttribute("order", order);
        return "order/order-confirmation"; // You will need to create this view
    }

    // Displays the order history for the current user
    @GetMapping
    public String orderHistory(Model model, HttpSession session) {
        User currentUser;
        try {
            currentUser = getCurrentUser(session);
        } catch (RuntimeException e) {
            return "redirect:/login";
        }

        List<Order> orders = orderService.findOrdersByUser(currentUser);
        model.addAttribute("orders", orders);
        return "order/order-history";
    }

    // Handles POST request to delete a completed order
    @PostMapping("/delete/{orderId}")
    public String deleteOrder(@PathVariable Long orderId,
                              HttpSession session,
                              RedirectAttributes redirectAttributes) {
        User currentUser;
        try {
            currentUser = getCurrentUser(session);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please log in to manage orders.");
            return "redirect:/login";
        }

        try {
            orderService.deleteCompletedOrder(orderId, currentUser);
            redirectAttributes.addFlashAttribute("successMessage", "Order #" + orderId + " has been successfully deleted.");
        } catch (AccessDeniedException | IllegalStateException e) {

            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (RuntimeException e) {

            logger.error("Error deleting order {}: {}", orderId, e.getMessage(), e);
            redirectAttributes.addFlashAttribute("errorMessage", "Error deleting order: " + e.getMessage());
        }

        return "redirect:/orders";
    }
}
