package com.example.ecommerce.controller;

import com.example.ecommerce.model.User;
import com.example.ecommerce.service.CartService;
import com.example.ecommerce.service.ProductService;
import com.example.ecommerce.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequiredArgsConstructor
public class HomeController {

    private final ProductService productService;
    private final UserService userService;
    private final CartService cartService;

    @GetMapping("/")
    public String home(Model model, Authentication auth) {
        model.addAttribute("products", productService.getAvailableProducts());
        addCartCount(model, auth);
        return "index";
    }

    @GetMapping("/login")
    public String login(Authentication auth) {
        // FIX: redirect already-authenticated users away from the login page
        if (auth != null && auth.isAuthenticated()) {
            return "redirect:/";
        }
        return "auth/login";
    }

    @GetMapping("/register")
    public String registerForm(Authentication auth) {
        // FIX: redirect already-authenticated users away from the register page
        if (auth != null && auth.isAuthenticated()) {
            return "redirect:/";
        }
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@RequestParam String username,
                           @RequestParam String email,
                           @RequestParam String password,
                           @RequestParam String confirmPassword,
                           RedirectAttributes ra) {
        // FIX: trim inputs to avoid whitespace-only registrations
        username = username.trim();
        email = email.trim();

        if (username.isBlank() || email.isBlank() || password.isBlank()) {
            ra.addFlashAttribute("error", "All fields are required.");
            return "redirect:/register";
        }
        if (!password.equals(confirmPassword)) {
            ra.addFlashAttribute("error", "Passwords do not match.");
            return "redirect:/register";
        }
        try {
            userService.registerUser(username, email, password);
            ra.addFlashAttribute("success", "Account created! Please login.");
            return "redirect:/login";
        } catch (IllegalArgumentException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/register";
        }
    }

    @GetMapping("/access-denied")
    public String accessDenied() {
        return "access-denied";
    }

    /**
     * Shared helper — adds the current user's cart item count to any model.
     * Other controllers should call CartService directly rather than injecting
     * HomeController, to avoid cross-controller coupling.
     */
    public void addCartCount(Model model, Authentication auth) {
        if (auth != null && auth.isAuthenticated()
                && !"anonymousUser".equals(auth.getPrincipal())) {  // FIX: guard against anonymous principal
            try {
                User user = userService.findByUsername(auth.getName());
                model.addAttribute("cartCount", cartService.getCartItemCount(user));
            } catch (Exception e) {
                model.addAttribute("cartCount", 0);
            }
        } else {
            model.addAttribute("cartCount", 0);
        }
    }
}
