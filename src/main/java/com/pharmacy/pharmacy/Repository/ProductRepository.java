package com.pharmacy.pharmacy.Repository;

import com.pharmacy.pharmacy.Entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ProductRepository extends JpaRepository<Product, Long> {

    // Example of an existing finder method
    List<Product> findByNameContainingIgnoreCase(String keyword);

    // No hard delete or native query here
}