package com.pharmacy.pharmacy.Service.Impl;

import com.pharmacy.pharmacy.Entity.*;
import com.pharmacy.pharmacy.Repository.*;
import com.pharmacy.pharmacy.Service.*;
import org.springframework.transaction.annotation.Transactional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class CartServiceImpl implements CartService {

    private static final Logger logger = LoggerFactory.getLogger(CartServiceImpl.class);

    @Autowired
    private CartRepository cartRepository;
    @Autowired
    private CartItemRepository cartItemRepository;
    @Autowired
    private ProductRepository productRepository;

    @Override
    @Transactional
    public Cart getCartForUser(User user) {
        // Find the cart by user ID. If it doesn't exist, create a new one.
        return cartRepository.findByUserId(user.getId()).orElseGet(() -> {
            logger.info("No cart found for user {}. Creating a new one.", user.getId());
            Cart newCart = new Cart();
            newCart.setUser(user);
            return cartRepository.save(newCart);
        });
    }

    @Override
    @Transactional
    public void addProductToCart(User user, Long productId, int quantity) {
        if (quantity <= 0) throw new IllegalArgumentException("Quantity must be positive.");

        Cart cart = getCartForUser(user); // This will now reliably get or create the cart.
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found: " + productId));

        int stock = product.getQuantity() != null ? product.getQuantity() : 0;
        if (stock < quantity)
            throw new RuntimeException("Insufficient stock for " + product.getName());

        Optional<CartItem> existingItem = cart.getItems().stream()
                .filter(item -> item.getProduct().getProductId().equals(productId))
                .findFirst();

        if (existingItem.isPresent()) {
            CartItem item = existingItem.get();
            int newQty = item.getQuantity() + quantity;
            if (stock < newQty)
                throw new RuntimeException("Not enough stock for " + product.getName());
            item.setQuantity(newQty);
            cartItemRepository.save(item);
        } else {
            CartItem newItem = new CartItem(cart, product, quantity);
            cart.addItem(newItem);
            cartItemRepository.save(newItem);
        }
    }

    @Override
    @Transactional
    public void updateItemQuantity(User user, Long cartItemId, int quantity) {
        CartItem item = findCartItemForUser(user, cartItemId);

        if (quantity <= 0) {
            removeItemFromCart(user, cartItemId);
            return;
        }

        Product product = item.getProduct();
        int stock = product.getQuantity() != null ? product.getQuantity() : 0;

        if (stock < quantity)
            throw new RuntimeException("Not enough stock for " + product.getName());

        item.setQuantity(quantity);
        cartItemRepository.save(item);
    }

    @Override
    @Transactional
    public void removeItemFromCart(User user, Long cartItemId) {
        CartItem item = findCartItemForUser(user, cartItemId);
        item.getCart().removeItem(item);
        cartItemRepository.delete(item);
        logger.info("Removed CartItem ID {}", cartItemId);
    }

    private CartItem findCartItemForUser(User user, Long cartItemId) {
        CartItem item = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new RuntimeException("Cart item not found: " + cartItemId));

        if (item.getCart() == null || !item.getCart().getUser().getId().equals(user.getId()))
            throw new SecurityException("User does not own this cart item.");
        return item;
    }

    @Override
    @Transactional
    public void clearCart(User user) {
        cartRepository.findByUserId(user.getId()).ifPresent(cart -> {
            cart.getItems().clear();
            cartRepository.save(cart);
            logger.info("Cleared all items from cart {}", cart.getId());
        });
    }
}
