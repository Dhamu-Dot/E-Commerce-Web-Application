package com.example.ecommerce.controller;

import com.example.ecommerce.model.Cart;
import com.example.ecommerce.model.Order;
import com.example.ecommerce.model.User;
import com.example.ecommerce.service.CartService;
import com.example.ecommerce.service.OrderService;
import com.example.ecommerce.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
@RequestMapping("/order")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final UserService userService;
    private final CartService cartService;

    private User getUser(Authentication auth) {
        return userService.findByUsername(auth.getName());
    }

    // ------------------------------------------------------------------ //
    //  Checkout
    // ------------------------------------------------------------------ //

    @GetMapping("/checkout")
    public String checkoutPage(Model model, Authentication auth) {
        User user = getUser(auth);
        Cart cart = cartService.getOrCreateCart(user);

        // Redirect if cart is empty
        if (cart.getItems().isEmpty()) {
            return "redirect:/cart?message=empty";
        }

        model.addAttribute("cart", cart);
        model.addAttribute("cartCount", cartService.getCartItemCount(user));
        return "order/checkout";
    }

    // ------------------------------------------------------------------ //
    //  Place Order
    // ------------------------------------------------------------------ //

    @PostMapping("/place")
    public String placeOrder(@RequestParam String shippingAddress,
                             Authentication auth,
                             RedirectAttributes ra) {
        // Validate address
        if (shippingAddress == null || shippingAddress.isBlank()) {
            ra.addFlashAttribute("error", "Shipping address is required.");
            return "redirect:/order/checkout";
        }

        try {
            User user = getUser(auth);
            Order order = orderService.placeOrder(user, shippingAddress.trim());
            ra.addFlashAttribute("success", "Order placed successfully!");
            return "redirect:/order/confirmation/" + order.getId();

        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/order/checkout";
        } catch (Exception e) {
            ra.addFlashAttribute("error", "An unexpected error occurred. Please try again.");
            return "redirect:/order/checkout";
        }
    }

    // ------------------------------------------------------------------ //
    //  Order Confirmation
    // ------------------------------------------------------------------ //

    @GetMapping("/confirmation/{id}")
    public String orderConfirmation(@PathVariable Long id,
                                    Model model,
                                    Authentication auth) {
        Order order = orderService.getOrderById(id);
        User user = getUser(auth);

        // Security: only owner or admin can view
        boolean isOwner = order.getUser().getId().equals(user.getId());
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!isOwner && !isAdmin) {
            return "redirect:/access-denied";
        }

        model.addAttribute("order", order);
        model.addAttribute("cartCount", cartService.getCartItemCount(user));
        return "order/confirmation";
    }

    // ------------------------------------------------------------------ //
    //  Order History
    // ------------------------------------------------------------------ //

    @GetMapping("/history")
    public String orderHistory(Model model, Authentication auth) {
        User user = getUser(auth);
        List<Order> orders = orderService.getUserOrders(user);

        // FIX: calculate counts in controller, not in template
        // Thymeleaf/SpEL cannot parse Java stream lambdas
        long deliveredCount = orders.stream()
                .filter(o -> o.getStatus() == Order.OrderStatus.DELIVERED)
                .count();

        long inProgressCount = orders.stream()
                .filter(o -> o.getStatus() != Order.OrderStatus.DELIVERED
                        && o.getStatus() != Order.OrderStatus.CANCELLED)
                .count();

        long cancelledCount = orders.stream()
                .filter(o -> o.getStatus() == Order.OrderStatus.CANCELLED)
                .count();

        model.addAttribute("orders", orders);
        model.addAttribute("deliveredCount", deliveredCount);
        model.addAttribute("inProgressCount", inProgressCount);
        model.addAttribute("cancelledCount", cancelledCount);
        model.addAttribute("cartCount", cartService.getCartItemCount(user));
        return "order/history";
    }

    // ------------------------------------------------------------------ //
    //  Order Details
    // ------------------------------------------------------------------ //

    @GetMapping("/details/{id}")
    public String orderDetails(@PathVariable Long id,
                               Model model,
                               Authentication auth) {
        Order order = orderService.getOrderById(id);
        User user = getUser(auth);

        // Security: only owner or admin can view
        boolean isOwner = order.getUser().getId().equals(user.getId());
        boolean isAdmin = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        if (!isOwner && !isAdmin) {
            return "redirect:/access-denied";
        }

        // FIX: calculate counts for details page as well
        long deliveredCount = orderService.getUserOrders(user).stream()
                .filter(o -> o.getStatus() == Order.OrderStatus.DELIVERED)
                .count();

        long inProgressCount = orderService.getUserOrders(user).stream()
                .filter(o -> o.getStatus() != Order.OrderStatus.DELIVERED
                        && o.getStatus() != Order.OrderStatus.CANCELLED)
                .count();

        long cancelledCount = orderService.getUserOrders(user).stream()
                .filter(o -> o.getStatus() == Order.OrderStatus.CANCELLED)
                .count();

        model.addAttribute("order", order);
        model.addAttribute("deliveredCount", deliveredCount);
        model.addAttribute("inProgressCount", inProgressCount);
        model.addAttribute("cancelledCount", cancelledCount);
        model.addAttribute("cartCount", cartService.getCartItemCount(user));
        return "order/details";
    }
}