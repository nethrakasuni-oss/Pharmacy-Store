package com.pharmacy.pharmacy.Service;

import com.pharmacy.pharmacy.Entity.Cart;
import com.pharmacy.pharmacy.Entity.User;

// Defines the contract for managing shopping cart operations
public interface CartService {


    Cart getCartForUser(User user);


    void addProductToCart(User user, Long productId, int quantity);


    void updateItemQuantity(User user, Long cartItemId, int quantity);


    void removeItemFromCart(User user, Long cartItemId);


    void clearCart(User user);
}