package com.pharmacy.pharmacy.Repository;

import com.pharmacy.pharmacy.Entity.Cart;
import com.pharmacy.pharmacy.Entity.CartItem;
import com.pharmacy.pharmacy.Entity.Product;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

// Repository interface for managing CartItem entities
@Repository
public interface CartItemRepository extends JpaRepository<CartItem, Long> {


    @Query("""
        SELECT ci 
        FROM CartItem ci
        WHERE ci.cart.user.id = :userId
    """)
    List<CartItem> findByCartUserId(@Param("userId") Integer userId);


    Optional<CartItem> findByCartAndProduct(Cart cart, Product product);





}