package com.example.ecommerce.service;

import com.example.ecommerce.model.*;
import com.example.ecommerce.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
@RequiredArgsConstructor
public class CartService {

    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;

    public Cart getOrCreateCart(User user) {
        return cartRepository.findByUser(user).orElseGet(() -> {
            Cart cart = new Cart();
            cart.setUser(user);
            return cartRepository.save(cart);
        });
    }

    @Transactional
    public Cart addToCart(User user, Long productId, int quantity) {
        if (quantity <= 0) {
            throw new RuntimeException("Quantity must be at least 1");
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new RuntimeException("Product not found"));

        if (!product.isAvailable()) {
            throw new RuntimeException("Product is out of stock");
        }

        Cart cart = getOrCreateCart(user);
        Optional<CartItem> existing = cartItemRepository.findByCartAndProduct(cart, product);

        if (existing.isPresent()) {
            CartItem item = existing.get();
            int newQty = item.getQuantity() + quantity;
            if (newQty > product.getQuantity()) {
                throw new RuntimeException("Not enough stock available. Only "
                        + product.getQuantity() + " unit(s) left.");
            }
            item.setQuantity(newQty);
            cartItemRepository.save(item);
        } else {
            if (quantity > product.getQuantity()) {
                throw new RuntimeException("Not enough stock available. Only "
                        + product.getQuantity() + " unit(s) left.");
            }
            CartItem item = new CartItem();
            item.setCart(cart);
            item.setProduct(product);
            item.setQuantity(quantity);
            cart.getItems().add(item);  // add to parent collection
            cartRepository.save(cart);  // cascade saves the new item
        }

        return cartRepository.findById(cart.getId()).orElse(cart);
    }

    /**
     * FIX: The original code used cartItemRepository.deleteById() which conflicts
     * with Cart's orphanRemoval=true + CascadeType.ALL. JPA sees the item still
     * in the in-memory collection and can re-insert it after the delete.
     * The correct approach is to remove the item from the parent collection
     * and save the cart — JPA's orphan removal then deletes it cleanly.
     */
    @Transactional
    public Cart removeFromCart(User user, Long cartItemId) {
        Cart cart = getOrCreateCart(user);

        CartItem item = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new RuntimeException("Cart item not found"));

        if (!item.getCart().getId().equals(cart.getId())) {
            throw new RuntimeException("Item does not belong to your cart");
        }

        // Remove from the parent collection — orphanRemoval handles the DELETE
        cart.getItems().removeIf(i -> i.getId().equals(cartItemId));
        cartRepository.save(cart);
        return cart;
    }

    /**
     * FIX: Same orphan-removal pattern for quantity updates.
     * When quantity <= 0 we remove the item via the collection.
     */
    @Transactional
    public Cart updateCartItemQuantity(User user, Long cartItemId, int quantity) {
        Cart cart = getOrCreateCart(user);

        CartItem item = cartItemRepository.findById(cartItemId)
                .orElseThrow(() -> new RuntimeException("Cart item not found"));

        if (!item.getCart().getId().equals(cart.getId())) {
            throw new RuntimeException("Item does not belong to your cart");
        }

        if (quantity <= 0) {
            // Remove via collection so orphanRemoval triggers correctly
            cart.getItems().removeIf(i -> i.getId().equals(cartItemId));
            cartRepository.save(cart);
        } else {
            Product product = item.getProduct();
            if (quantity > product.getQuantity()) {
                throw new RuntimeException("Not enough stock available. Only "
                        + product.getQuantity() + " unit(s) left.");
            }
            item.setQuantity(quantity);
            cartItemRepository.save(item);
        }

        return cartRepository.findById(cart.getId()).orElse(cart);
    }

    @Transactional
    public void clearCart(User user) {
        Cart cart = getOrCreateCart(user);
        cartItemRepository.deleteAllByCart(cart);
        cart.getItems().clear();
        cartRepository.save(cart);
    }

    public int getCartItemCount(User user) {
        return cartRepository.findByUser(user)
                .map(Cart::getTotalItems)
                .orElse(0);
    }
}