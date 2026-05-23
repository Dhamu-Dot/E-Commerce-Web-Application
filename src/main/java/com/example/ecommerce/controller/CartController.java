package com.example.ecommerce.controller;

import com.example.ecommerce.model.Cart;
import com.example.ecommerce.model.User;
import com.example.ecommerce.service.CartService;
import com.example.ecommerce.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;
    private final UserService userService;

    // FIX: Removed direct injection of HomeController.
    // Injecting a @Controller as a dependency into another @Controller creates
    // a tight coupling and can cause Spring proxy issues. Cart count is now
    // fetched directly via CartService, keeping each controller self-contained.

    private User getUser(Authentication auth) {
        return userService.findByUsername(auth.getName());
    }

    @GetMapping
    public String viewCart(Model model, Authentication auth) {
        User user = getUser(auth);
        Cart cart = cartService.getOrCreateCart(user);
        model.addAttribute("cart", cart);
        // FIX: add cartCount directly instead of delegating to HomeController
        model.addAttribute("cartCount", cartService.getCartItemCount(user));
        return "cart/view";
    }

    @PostMapping("/add")
    public String addToCart(@RequestParam Long productId,
                            @RequestParam(defaultValue = "1") int quantity,
                            Authentication auth,
                            RedirectAttributes ra) {
        // FIX: validate quantity is positive before calling service
        if (quantity <= 0) {
            ra.addFlashAttribute("error", "Quantity must be at least 1.");
            return "redirect:/products/" + productId;
        }
        try {
            User user = getUser(auth);
            cartService.addToCart(user, productId, quantity);
            ra.addFlashAttribute("success", "Item added to cart!");
        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/products/" + productId;
    }

    @PostMapping("/remove/{itemId}")
    public String removeFromCart(@PathVariable Long itemId, Authentication auth) {
        User user = getUser(auth);
        cartService.removeFromCart(user, itemId);
        return "redirect:/cart";
    }

    @PostMapping("/update/{itemId}")
    public String updateQuantity(@PathVariable Long itemId,
                                 @RequestParam int quantity,
                                 Authentication auth,
                                 RedirectAttributes ra) {
        // FIX: surface stock-exceeded errors to the user instead of swallowing them
        try {
            User user = getUser(auth);
            cartService.updateCartItemQuantity(user, itemId, quantity);
        } catch (RuntimeException e) {
            ra.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/cart";
    }

    @PostMapping("/clear")
    public String clearCart(Authentication auth) {
        User user = getUser(auth);
        cartService.clearCart(user);
        return "redirect:/cart";
    }
}
