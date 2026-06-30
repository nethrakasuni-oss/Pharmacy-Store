package com.pharmacy.pharmacy.Controller;

import com.pharmacy.pharmacy.Entity.Product;
import com.pharmacy.pharmacy.Entity.User;
import com.pharmacy.pharmacy.Service.ProductService;
import com.pharmacy.pharmacy.Service.UserService;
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
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.List;
import com.pharmacy.pharmacy.Entity.ProductReview;
import com.pharmacy.pharmacy.Service.ProductReviewService;

@Controller
@RequestMapping("/products")
public class ProductController {

    private static final Logger logger = LoggerFactory.getLogger(ProductController.class);
    private final ProductService productService;
    private final StorageService storageService;

    @Autowired
    public ProductController(ProductService productService, StorageService storageService) {
        this.productService = productService;
        this.storageService = storageService;
    }

    @Autowired
    private UserService userService;

    @Autowired
    private ProductReviewService reviewService;

    private User getCurrentUser(HttpSession session) {
        Object userIdAttribute = session.getAttribute("loggedInUserId");
        if (userIdAttribute == null || !(userIdAttribute instanceof Integer)) {
            return null;
        }
        Integer userId = (Integer) userIdAttribute;
        return userService.findUserById(userId).orElse(null);
    }

    private boolean isPharmacist(HttpSession session) {
        String role = (String) session.getAttribute("loggedInUserRole");
        return "PHARMACIST".equals(role);
    }

    @GetMapping("/add")
    public String showAddProductForm(Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        if (!isPharmacist(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Access Denied: You do not have permission to add products.");
            return "redirect:/products/list";
        }
        if (!model.containsAttribute("product")) {
            model.addAttribute("product", new Product());
        }
        return "product/product-form";
    }

    @PostMapping("/add")
    public String addProduct(@ModelAttribute("product") Product product,
                             BindingResult bindingResult,
                             @RequestParam("imageFile") MultipartFile imageFile,
                             HttpSession session, RedirectAttributes redirectAttributes) {
        if (!isPharmacist(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Access Denied: You do not have permission to add products.");
            return "redirect:/products/list";
        }
        if (imageFile == null || imageFile.isEmpty()) {
            redirectAttributes.addFlashAttribute("errorMessage", "Please select an image file.");
            redirectAttributes.addFlashAttribute("product", product);
            return "redirect:/products/add";
        }
        try {
            String filename = storageService.storeAndGetFilename(imageFile);
            product.setImageUrl(filename);
            productService.saveProduct(product);
            redirectAttributes.addFlashAttribute("successMessage", "Medicine added successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error adding medicine: " + e.getMessage());
            redirectAttributes.addFlashAttribute("product", product);
            return "redirect:/products/add";
        }
        return "redirect:/products/list";
    }

    @GetMapping("/list")
    public String listProducts(Model model,
                               @RequestParam(value = "keyword", required = false) String keyword) {
        List<Product> products;
        if (keyword != null && !keyword.trim().isEmpty()) {
            products = productService.searchProductsByName(keyword);
        } else {
            products = productService.getAllProducts();
        }
        model.addAttribute("products", products);
        model.addAttribute("keyword", keyword);
        return "product/products-list";
    }

    @GetMapping("/list/edit")
    public String listProductEdit(Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        if (!isPharmacist(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Access Denied: You do not have permission to edit products.");
            return "redirect:/products/list";
        }
        List<Product> products = productService.getAllProducts();
        model.addAttribute("products", products);
        return "product/product-edit-list";
    }

    @GetMapping("/list/edit/{id}")
    public String showEditProductForm(@PathVariable Long id, Model model, HttpSession session, RedirectAttributes redirectAttributes) {
        if (!isPharmacist(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Access Denied: You do not have permission to edit products.");
            return "redirect:/products/list";
        }
        if (!model.containsAttribute("product")) {
            Product product = productService.getProductById(id)
                    .orElseThrow(() -> new IllegalArgumentException("Invalid product ID: " + id));
            model.addAttribute("product", product);
        }
        return "product/product-edit-form";
    }

    @PostMapping("/update")
    public String updateProduct(@ModelAttribute("product") Product product,
                                BindingResult bindingResult,
                                @RequestParam("imageFile") MultipartFile imageFile,
                                HttpSession session, RedirectAttributes redirectAttributes) {
        if (!isPharmacist(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "Access Denied: You do not have permission to update products.");
            return "redirect:/products/list";
        }
        Long productId = product.getProductId();
        if (productId == null) {
            redirectAttributes.addFlashAttribute("errorMessage", "Invalid product ID for update.");
            return "redirect:/products/list/edit";
        }
        try {
            Product existingProduct = productService.getProductById(productId)
                    .orElseThrow(() -> new RuntimeException("Product not found with id: " + productId));
            existingProduct.setName(product.getName());
            existingProduct.setDescription(product.getDescription());
            existingProduct.setPrice(product.getPrice());
            existingProduct.setQuantity(product.getQuantity());
            existingProduct.setStatus(product.getStatus());
            if (imageFile != null && !imageFile.isEmpty()) {
                if (existingProduct.getImageUrl() != null && !existingProduct.getImageUrl().isBlank()) {
                    storageService.delete(existingProduct.getImageUrl());
                }
                String newFilename = storageService.storeAndGetFilename(imageFile);
                existingProduct.setImageUrl(newFilename);
            }
            productService.saveProduct(existingProduct);
            redirectAttributes.addFlashAttribute("successMessage", "Product updated successfully!");
        } catch (Exception e) {
            redirectAttributes.addFlashAttribute("errorMessage", "Error updating product: " + e.getMessage());
            redirectAttributes.addFlashAttribute("product", product);
            return "redirect:/products/list/edit/" + productId;
        }
        return "redirect:/products/list/edit";
    }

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

    @GetMapping("/detail/{productId}")
    public String viewProductDetail(@PathVariable Long productId, Model model) {
        Product product = productService.getProductById(productId)
                .orElse(null);
        if (product == null) {
            return "redirect:/products/list";
        }
        List<ProductReview> reviews = reviewService.getReviewsForProduct(productId);
        model.addAttribute("product", product);
        model.addAttribute("reviews", reviews);
        return "product/product-detail";
    }

    @PostMapping("/delete")
    public String deleteProduct(@RequestParam("productId") Long productId,
                                HttpSession session,
                                RedirectAttributes redirectAttributes) {

        if (!isPharmacist(session)) {
            redirectAttributes.addFlashAttribute("errorMessage", "You do not have permission to delete products.");
            return "redirect:/products/list";
        }

        try {
            productService.getProductById(productId).ifPresent(product -> {
                if (product.getImageUrl() != null && !product.getImageUrl().isBlank()) {
                    try {
                        storageService.delete(product.getImageUrl());
                    } catch (Exception e) {
                        logger.error("Could not delete image file {} for product ID {}: {}", product.getImageUrl(), productId, e.getMessage());
                    }
                }
            });

            productService.deleteProduct(productId);
            redirectAttributes.addFlashAttribute("successMessage", "Product deleted successfully!");
            return "redirect:/products/list/edit";

        } catch (RuntimeException e) {
            logger.error("Error deleting product ID {}: {}", productId, e.getMessage(), e);
            redirectAttributes.addFlashAttribute("errorMessage", "Error deleting product: " + e.getMessage());
            return "redirect:/products/list/edit";
        } catch (Exception e) {
            logger.error("Unexpected error deleting product ID {}: {}", productId, e.getMessage(), e);
            redirectAttributes.addFlashAttribute("errorMessage", "An unexpected error occurred during deletion.");
            return "redirect:/products/list/edit";
        }
    }
}
