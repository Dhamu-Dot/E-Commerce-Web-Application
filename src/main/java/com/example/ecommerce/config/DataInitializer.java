package com.example.ecommerce.config;

import com.example.ecommerce.model.Product;
import com.example.ecommerce.model.User;
import com.example.ecommerce.repository.ProductRepository;
import com.example.ecommerce.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

@Component
@RequiredArgsConstructor
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final ProductRepository productRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        // Create admin user if not exists
        if (!userRepository.existsByUsername("admin")) {
            User admin = new User(
                    "admin",
                    "admin@shop.com",
                    passwordEncoder.encode("admin123"),
                    User.Role.ADMIN
            );
            userRepository.save(admin);
            System.out.println("✅ Admin user created: username=admin, password=admin123");
        }

        // Create sample products if none exist
        if (productRepository.count() == 0) {
            productRepository.save(createProduct(
                    "Wireless Headphones",
                    "Premium noise-cancelling wireless headphones with 30hr battery life.",
                    new BigDecimal("1499.00"), 15, "Electronics",
                    "https://images.unsplash.com/photo-1505740420928-5e560c06d30e?w=400"));

            productRepository.save(createProduct(
                    "Running Shoes",
                    "Lightweight and breathable running shoes for everyday comfort.",
                    new BigDecimal("2999.00"), 20, "Footwear",
                    "https://images.unsplash.com/photo-1542291026-7eec264c27ff?w=400"));

            productRepository.save(createProduct(
                    "Smart Watch",
                    "Fitness tracker with heart rate monitor, GPS, and 7-day battery.",
                    new BigDecimal("5999.00"), 8, "Electronics",
                    "https://images.unsplash.com/photo-1523275335684-37898b6baf30?w=400"));

            productRepository.save(createProduct(
                    "Cotton T-Shirt",
                    "100% organic cotton t-shirt, available in multiple colors.",
                    new BigDecimal("499.00"), 50, "Clothing",
                    "https://images.unsplash.com/photo-1521572163474-6864f9cf17ab?w=400"));

            productRepository.save(createProduct(
                    "Coffee Maker",
                    "Programmable 12-cup coffee maker with keep-warm plate.",
                    new BigDecimal("3499.00"), 10, "Kitchen",
                    "https://images.unsplash.com/photo-1495474472287-4d71bcdd2085?w=400"));

            productRepository.save(createProduct(
                    "Backpack",
                    "Water-resistant 30L backpack with laptop compartment.",
                    new BigDecimal("1299.00"), 25, "Bags",
                    "https://images.unsplash.com/photo-1553062407-98eeb64c6a62?w=400"));

            System.out.println("✅ Sample products created");
        }
    }

    private Product createProduct(String name, String description, BigDecimal price,
                                  int quantity, String category, String imageUrl) {
        Product p = new Product();
        p.setName(name);
        p.setDescription(description);
        p.setPrice(price);
        p.setQuantity(quantity);
        p.setCategory(category);
        p.setImageUrl(imageUrl);
        return p;
    }
}
