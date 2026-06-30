package com.pharmacy.pharmacy.Controller;

import com.pharmacy.pharmacy.Entity.Enums.OrderStatus;
import com.pharmacy.pharmacy.Entity.Order;
import com.pharmacy.pharmacy.Entity.StockAlert;
import com.pharmacy.pharmacy.Service.OrderService;
import com.pharmacy.pharmacy.Service.StockAlertService;
import com.pharmacy.pharmacy.Storage.StorageFileNotFoundException;
import com.pharmacy.pharmacy.Storage.StorageService;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/pharmacist")
public class PharmacistController {

    private static final Logger logger = LoggerFactory.getLogger(PharmacistController.class);

    @Autowired
    private StockAlertService stockAlertService;

    @Autowired
    private OrderService orderService;

    @Autowired
    private StorageService storageService;

    private boolean isDoctor(HttpSession session) {
        String role = (String) session.getAttribute("loggedInUserRole");
        return "DOCTOR".equals(role);
    }

    @GetMapping("/alerts")
    public String viewStockAlerts(Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        if (!isDoctor(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Access Denied: You do not have permission to view this page.");
            return "redirect:/products/list";
        }
        List<StockAlert> alerts = stockAlertService.getUnacknowledgedAlerts();
        model.addAttribute("alerts", alerts);
        model.addAttribute("alertCount", alerts.size());
        return "pharmacist/stock-alerts-view";
    }

    @PostMapping("/alerts/acknowledge/{alertId}")
    public String acknowledgeAlert(@PathVariable Long alertId, HttpSession session, RedirectAttributes redirectAttributes) {
        if (!isDoctor(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Access Denied: You do not have permission to perform this action.");
            return "redirect:/products/list";
        }
        try {
            stockAlertService.acknowledgeAlert(alertId);
            redirectAttributes.addFlashAttribute("successMessage", "Alert ID " + alertId + " acknowledged.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Failed to acknowledge alert: " + e.getMessage());
        }
        return "redirect:/pharmacist/alerts";
    }

    @GetMapping("/orders/pending")
    public String viewPendingOrders(Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        if (!isDoctor(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Access Denied: You do not have permission to view pending orders.");
            return "redirect:/products/list";
        }
        List<Order> pendingOrders = orderService.findOrdersByStatus(OrderStatus.PENDING_APPROVAL);
        model.addAttribute("orders", pendingOrders);
        model.addAttribute("pendingCount", pendingOrders.size());
        return "pharmacist/pending-orders-view";
    }

    @PostMapping("/orders/approve/{orderId}")
    public String approveOrder(@PathVariable Long orderId, HttpSession session, RedirectAttributes redirectAttributes) {
        if (!isDoctor(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Access Denied: You do not have permission to approve orders.");
            return "redirect:/products/list";
        }
        try {
            orderService.approveOrder(orderId);
            redirectAttributes.addFlashAttribute("successMessage", "Order #" + orderId + " approved and sent to delivery queue.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error approving order: " + e.getMessage());
        }
        return "redirect:/pharmacist/orders/pending";
    }

    @PostMapping("/orders/reject/{orderId}")
    public String rejectOrder(@PathVariable Long orderId, HttpSession session, RedirectAttributes redirectAttributes) {
        if (!isDoctor(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Access Denied: You do not have permission to reject orders.");
            return "redirect:/products/list";
        }
        try {
            orderService.updateOrderStatus(orderId, OrderStatus.REJECTED);
            redirectAttributes.addFlashAttribute("successMessage", "Order #" + orderId + " has been REJECTED.");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error rejecting order: " + e.getMessage());
        }
        return "redirect:/pharmacist/orders/pending";
    }

    @GetMapping("/orders/prescriptions/{filename:.+}")
    @ResponseBody
    public ResponseEntity<Resource> servePrescriptionFile(@PathVariable String filename, HttpSession session) {
        if (!isDoctor(session)) {
            return ResponseEntity.status(403).build(); // Forbidden
        }
        try {
            Resource file = storageService.loadAsResource(filename);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + file.getFilename() + "\"")
                    .body(file);
        } catch (StorageFileNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}
