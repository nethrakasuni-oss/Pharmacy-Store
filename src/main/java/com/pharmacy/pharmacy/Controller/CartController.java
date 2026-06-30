package com.pharmacy.pharmacy.Controller;
import com.pharmacy.pharmacy.Entity.Cart;
import com.pharmacy.pharmacy.Entity.CartItem;
import com.pharmacy.pharmacy.Entity.User;
import com.pharmacy.pharmacy.Service.CartService;
import com.pharmacy.pharmacy.Service.OrderService;
import com.pharmacy.pharmacy.Service.UserService;
import com.pharmacy.pharmacy.Storage.StorageFileNotFoundException;
import com.pharmacy.pharmacy.Storage.StorageService;
import com.pharmacy.pharmacy.Entity.Enums.PaymentMethod;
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

import java.math.BigDecimal;
import java.util.List;

// Manages shopping cart operations
@Controller
@RequestMapping("/cart")
public class  CartController {

    private static final Logger logger = LoggerFactory.getLogger(CartController.class);

    @Autowired private CartService cartService;
    @Autowired private UserService userService;
    @Autowired private OrderService orderService;
    @Autowired private StorageService storageService;

    // Retrieves the currently logged-in user from the session
    private User getCurrentUser(HttpSession session) {

        Object userIdAttribute = session.getAttribute("loggedInUserId");


        if (userIdAttribute == null) {
            throw new RuntimeException("User not authenticated or session expired.");
        }


        if (!(userIdAttribute instanceof Integer)) {




            throw new RuntimeException("Session data corruption. Please log in again.");
        }

        Integer userId = (Integer) userIdAttribute;


        return userService.findUserById(userId)
                .orElseThrow(() -> new RuntimeException("Logged-in user (ID " + userId + ") is missing from database."));
    }

    // Displays the user's shopping cart
    @GetMapping
    public String viewCart(Model model, HttpSession session) {
        User currentUser;
        try {
            currentUser = getCurrentUser(session);
        } catch (RuntimeException e) {
            logger.warn("Access blocked: {}", e.getMessage());

            return "redirect:/login?error=auth";
        }

        Cart cart = cartService.getCartForUser(currentUser);
        model.addAttribute("cart", cart);


        BigDecimal total = BigDecimal.ZERO;
        if (cart.getItems() != null) {
            for (CartItem item : cart.getItems()) {
                if (item.getProduct() != null && item.getProduct().getPrice() != null) {
                    int quantity = Math.max(0, item.getQuantity());
                    total = total.add(item.getProduct().getPrice().multiply(BigDecimal.valueOf(quantity)));
                }
            }
        }
        model.addAttribute("cartTotal", total);

        return "cart/cart-view";
    }

    // Adds a product to the cart
    @PostMapping("/add")
    public String addToCart(@RequestParam("productId") Long productId,
                            @RequestParam("quantity") int quantity,
                            HttpSession session,
                            RedirectAttributes redirectAttributes) {

        User currentUser;
        try {
            currentUser = getCurrentUser(session);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please log in to add items to the cart.");
            return "redirect:/login";
        }

        try {
            cartService.addProductToCart(currentUser, productId, quantity);
            redirectAttributes.addFlashAttribute("successMessage", "Product added to cart!");
        } catch (IllegalArgumentException | SecurityException e) {
            logger.warn("Failed adding product {} to cart for user {}: {}", productId, currentUser.getId(), e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (RuntimeException e) {
            logger.error("Error adding product {} to cart for user {}: {}", productId, currentUser.getId(), e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Error adding product: " + e.getMessage());
        } catch (Exception e) {
            logger.error("Unexpected error adding product {} to cart for user {}: {}", productId, currentUser.getId(), e.getMessage(), e);
            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred.");
        }

        return "redirect:/products/list";
    }

    // Updates the quantity of an item in the cart
    @PostMapping("/update")
    public String updateCartItem(@RequestParam("cartItemId") Long cartItemId,
                                 @RequestParam("quantity") int quantity,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        User currentUser;
        try {
            currentUser = getCurrentUser(session);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please log in to update your cart.");
            return "redirect:/login";
        }

        try {
            cartService.updateItemQuantity(currentUser, cartItemId, quantity);
            redirectAttributes.addFlashAttribute("successMessage", "Cart updated.");
        } catch (IllegalArgumentException | SecurityException e) {
            logger.warn("Failed updating cart item {} for user {}: {}", cartItemId, currentUser.getId(), e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (RuntimeException e) {
            logger.error("Error updating cart item {} for user {}: {}", cartItemId, currentUser.getId(), e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Error updating cart: " + e.getMessage());
        } catch (Exception e) {
            logger.error("Unexpected error updating cart item {} for user {}: {}", cartItemId, currentUser.getId(), e.getMessage(), e);
            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred.");
        }
        return "redirect:/cart";
    }

    // Removes an item from the cart
    @PostMapping("/remove")
    public String removeCartItem(@RequestParam("cartItemId") Long cartItemId,
                                 HttpSession session,
                                 RedirectAttributes redirectAttributes) {
        User currentUser;
        try {
            currentUser = getCurrentUser(session);
        } catch (RuntimeException e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please log in to modify your cart.");
            return "redirect:/login";
        }

        try {
            cartService.removeItemFromCart(currentUser, cartItemId);
            redirectAttributes.addFlashAttribute("successMessage", "Item removed from cart.");
        } catch (SecurityException e) {
            logger.warn("Failed removing cart item {} for user {}: {}", cartItemId, currentUser.getId(), e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        } catch (RuntimeException e) {
            logger.error("Error removing cart item {} for user {}: {}", cartItemId, currentUser.getId(), e.getMessage());
            redirectAttributes.addFlashAttribute("errorMessage", "Error removing item: " + e.getMessage());
        } catch (Exception e) {
            logger.error("Unexpected error removing cart item {} for user {}: {}", cartItemId, currentUser.getId(), e.getMessage(), e);
            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred.");
        }
        return "redirect:/cart";
    }


    // Serves images for products
    @GetMapping("/images/{filename:.+}")
    @ResponseBody
    public ResponseEntity<Resource> serveFile(@PathVariable String filename) {
        try {
            Resource file = storageService.loadAsResource(filename);
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + file.getFilename() + "\"")
                    .body(file);
        } catch (StorageFileNotFoundException e) {
            return ResponseEntity.notFound().build();
        } catch (Exception e) {
            return ResponseEntity.internalServerError().build();
        }
    }
}