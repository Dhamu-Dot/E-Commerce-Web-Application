package com.example.ecommerce.service;

import com.example.ecommerce.model.*;
import com.example.ecommerce.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final CartService cartService;
    private final CartRepository cartRepository;
    private final ProductRepository productRepository;

    @Transactional
    public Order placeOrder(User user, String shippingAddress) {
        if (shippingAddress == null || shippingAddress.isBlank()) {
            throw new RuntimeException("Shipping address is required");
        }

        Cart cart = cartService.getOrCreateCart(user);

        if (cart.getItems().isEmpty()) {
            throw new RuntimeException("Cart is empty");
        }

        // FIX: snapshot cart items into a plain list BEFORE
        // any modifications so Hibernate does not lose track
        // of them mid-transaction
        List<CartItem> snapshot = new ArrayList<>(cart.getItems());

        Order order = new Order();
        order.setUser(user);
        order.setShippingAddress(shippingAddress.trim());

        BigDecimal total = BigDecimal.ZERO;

        for (CartItem cartItem : snapshot) {

            // FIX: re-fetch product inside the transaction
            // to get the latest stock and avoid stale reads
            Product product = productRepository.findById(
                            cartItem.getProduct().getId())
                    .orElseThrow(() -> new RuntimeException(
                            "Product not found: "
                                    + cartItem.getProduct().getName()));

            if (product.getQuantity() < cartItem.getQuantity()) {
                throw new RuntimeException(
                        "Insufficient stock for: " + product.getName()
                                + ". Only " + product.getQuantity()
                                + " unit(s) available.");
            }

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setQuantity(cartItem.getQuantity());
            orderItem.setPriceAtPurchase(product.getPrice());
            order.getItems().add(orderItem);

            total = total.add(product.getPrice()
                    .multiply(BigDecimal.valueOf(cartItem.getQuantity())));

            // Deduct stock
            product.setQuantity(product.getQuantity() - cartItem.getQuantity());
            productRepository.save(product);
        }

        order.setTotalAmount(total);

        // FIX: save order FIRST, then clear cart
        // Previously clearing cart first caused Hibernate to
        // lose the CartItem references still in the loop
        Order saved = orderRepository.save(order);

        // FIX: clear cart items directly via the cart
        // instead of going through CartService which
        // reloads the cart and causes the stale conflict
        cart.getItems().clear();
        cartRepository.save(cart);

        return saved;
    }

    public List<Order> getUserOrders(User user) {
        return orderRepository.findByUserOrderByOrderDateDesc(user);
    }

    public Order getOrderById(Long id) {
        return orderRepository.findById(id)
                .orElseThrow(() -> new RuntimeException(
                        "Order not found: " + id));
    }

    public List<Order> getAllOrders() {
        return orderRepository.findAll();
    }

    @Transactional
    public Order updateOrderStatus(Long orderId,
                                   Order.OrderStatus newStatus) {
        Order order = getOrderById(orderId);

        if (order.getStatus() == Order.OrderStatus.CANCELLED) {
            throw new RuntimeException(
                    "Cannot update a cancelled order");
        }
        if (order.getStatus() == Order.OrderStatus.DELIVERED
                && newStatus != Order.OrderStatus.DELIVERED) {
            throw new RuntimeException(
                    "Cannot revert a delivered order");
        }

        order.setStatus(newStatus);
        return orderRepository.save(order);
    }
}