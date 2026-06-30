package com.pharmacy.pharmacy.Service;

import com.pharmacy.pharmacy.Entity.Product;

import java.util.List;
import java.util.Optional;

// Defines the contract for managing product inventory
public interface ProductService {


    Product saveProduct(Product product);


    Optional<Product> getProductById(Long productId);


    List<Product> getAllProducts();


    void deleteProduct(Long productId);





    List<Product> searchProductsByName(String keyword);
}