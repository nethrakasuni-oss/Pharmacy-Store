package com.pharmacy.pharmacy.Repository;

import com.pharmacy.pharmacy.Entity.Cart;
import com.pharmacy.pharmacy.Entity.User;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;


// Repository interface for managing Cart entities
@Repository
public interface CartRepository extends JpaRepository<Cart, Long> {

    /**
     * Finds a Cart by the associated User ID, eagerly fetching all CartItems and their Products.
     */
    @Query("""
    SELECT DISTINCT c 
    FROM Cart c
    LEFT JOIN FETCH c.items i
    LEFT JOIN FETCH i.product
    WHERE c.user.id = :userId
""")
    Optional<Cart> findByUserIdWithItems(@Param("userId") Integer userId);

    /**
     * Finds a Cart by the associated User ID (simple find, used for clearCart).
     */
    Optional<Cart> findByUserId(Integer userId);


}