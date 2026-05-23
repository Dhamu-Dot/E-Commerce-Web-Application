package com.example.ecommerce.service;

import com.example.ecommerce.model.Product;
import com.example.ecommerce.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    public List<Product> getAllProducts() {
        return productRepository.findAll();
    }

    public List<Product> getAvailableProducts() {
        return productRepository.findByQuantityGreaterThan(0);
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Product not found: " + id));
    }

    public Product saveProduct(Product product) {
        // FIX: default category to "General" if null/blank to satisfy @NotBlank constraint
        if (product.getCategory() == null || product.getCategory().isBlank()) {
            product.setCategory("General");
        }
        // FIX: default quantity to 0 if null
        if (product.getQuantity() == null) {
            product.setQuantity(0);
        }
        return productRepository.save(product);
    }

    public void deleteProduct(Long id) {
        // FIX: verify product exists before attempting delete to give a clearer error
        if (!productRepository.existsById(id)) {
            throw new RuntimeException("Product not found: " + id);
        }
        productRepository.deleteById(id);
    }

    public Product addStock(Long id, int amount) {
        if (amount <= 0) {
            throw new IllegalArgumentException("Stock amount must be positive");   // FIX: validate input
        }
        Product product = getProductById(id);
        product.setQuantity(product.getQuantity() + amount);
        return productRepository.save(product);
    }

    /**
     * FIX: was only searching by name; now delegates to the JPQL query that
     * searches both name AND description for broader, more useful results.
     */
    public List<Product> searchProducts(String query) {
        if (query == null || query.isBlank()) {
            return getAvailableProducts();
        }
        return productRepository.searchByNameOrDescription(query.trim());
    }

    public List<String> getAllCategories() {
        return productRepository.findAll().stream()
                .map(Product::getCategory)
                .filter(c -> c != null && !c.isBlank())    // FIX: exclude null/blank categories
                .distinct()
                .sorted()
                .toList();
    }

    // FIX: added missing method — used by ProductController's category filter
    public List<Product> getProductsByCategory(String category) {
        return productRepository.findByCategoryIgnoreCase(category);
    }
}
