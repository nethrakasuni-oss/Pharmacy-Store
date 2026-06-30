package com.pharmacy.pharmacy.Controller;

import com.pharmacy.pharmacy.Entity.Enums.OrderStatus;
import com.pharmacy.pharmacy.Entity.User;
import com.pharmacy.pharmacy.Service.DeliveryService;
import com.pharmacy.pharmacy.Service.UserService;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/delivery")
public class DeliveryController {

    private static final Logger logger = LoggerFactory.getLogger(DeliveryController.class);

    @Autowired
    private DeliveryService deliveryService;

    @Autowired
    private UserService userService;

    private User getCurrentUser(HttpSession session) {
        Object userIdAttribute = session.getAttribute("loggedInUserId");
        if (userIdAttribute == null || !(userIdAttribute instanceof Integer)) {
            throw new RuntimeException("User not authenticated or session invalid.");
        }
        Integer userId = (Integer) userIdAttribute;
        return userService.findUserById(userId)
                .orElseThrow(() -> new RuntimeException("Logged-in user (ID: " + userId + ") not found in database."));
    }

    private boolean isDeliveryPersonal(HttpSession session) {
        String role = (String) session.getAttribute("loggedInUserRole");
        return "DELIVERY_PERSONAL".equals(role);
    }

    @GetMapping("/queue")
    public String viewDeliveryQueue(Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        if (!isDeliveryPersonal(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Access Denied: You do not have permission to view the delivery queue.");
            return "redirect:/products/list";
        }

        try {
            model.addAttribute("deliveries", deliveryService.getDeliveryQueue());
            model.addAttribute("deliveryStatuses", List.of(OrderStatus.PROCESSING, OrderStatus.SHIPPED, OrderStatus.DELIVERED));
            return "delivery/delivery-queue";
        } catch (Exception e) {
            logger.error("Error fetching delivery queue: {}", e.getMessage(), e);
            model.addAttribute("errorMessage", "Could not load the delivery queue.");
            return "delivery/delivery-queue";
        }
    }

    @PostMapping("/update/{orderId}")
    public String updateOrderStatus(
            @PathVariable Long orderId,
            @RequestParam("status") OrderStatus newStatus,
            @RequestParam(value = "redirectPath", defaultValue = "/delivery/queue") String redirectPath,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (!isDeliveryPersonal(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Access Denied: You do not have permission to update delivery status.");
            return "redirect:/products/list";
        }

        User currentUser = getCurrentUser(session);

        try {
            deliveryService.updateDeliveryStatus(orderId, newStatus, currentUser);
            redirectAttributes.addFlashAttribute("successMessage", "Order #" + orderId + " status updated to " + newStatus.name().replace('_',' '));
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error updating status: " + e.getMessage());
        }
        return "redirect:" + redirectPath;
    }

    @PostMapping("/assign/order/{orderId}")
    public String assignOrderToSelf(@PathVariable Long orderId,
                                    HttpSession session,
                                    RedirectAttributes redirectAttributes) {
        if (!isDeliveryPersonal(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Access Denied: You do not have permission to assign orders.");
            return "redirect:/products/list";
        }

        User currentUser = getCurrentUser(session);

        try {
            deliveryService.assignOrderToDriver(orderId, currentUser);
            redirectAttributes.addFlashAttribute("successMessage", "Order #" + orderId + " has been assigned to you.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error: " + e.getMessage());
        }
        return "redirect:/delivery/queue";
    }

    @PostMapping("/delete/{deliveryId}")
    public String deleteDeliveryRecord(
            @PathVariable Long deliveryId,
            @RequestParam(value = "redirectPath", defaultValue = "/delivery/queue") String redirectPath,
            HttpSession session,
            RedirectAttributes redirectAttributes) {

        if (!isDeliveryPersonal(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Access Denied: You do not have permission to delete delivery records.");
            return "redirect:/products/list";
        }

        User currentUser = getCurrentUser(session);

        try {
            deliveryService.deleteCompletedDelivery(deliveryId, currentUser);
            redirectAttributes.addFlashAttribute("successMessage", "Completed delivery record #" + deliveryId + " successfully removed.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error deleting record: " + e.getMessage());
        }
        return "redirect:" + redirectPath;
    }
}
