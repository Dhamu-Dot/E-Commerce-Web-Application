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

@Controller
@RequestMapping("/products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final CartService cartService;
    private final UserService userService;

    // FIX: Removed direct injection of HomeController.
    // Cart count is fetched from CartService to avoid cross-controller coupling.

    @GetMapping
    public String listProducts(@RequestParam(required = false) String search,
                               @RequestParam(required = false) String category,
                               Model model, Authentication auth) {
        if (search != null && !search.isBlank()) {
            model.addAttribute("products", productService.searchProducts(search));
            model.addAttribute("search", search);
        } else if (category != null && !category.isBlank()) {
            model.addAttribute("products", productService.getAllProducts().stream()
                    .filter(p -> p.getCategory().equalsIgnoreCase(category))
                    .toList());
            model.addAttribute("selectedCategory", category);
        } else {
            model.addAttribute("products", productService.getAvailableProducts());
        }
        model.addAttribute("categories", productService.getAllCategories());
        addCartCount(model, auth);
        return "product/list";
    }

    @GetMapping("/{id}")
    public String productDetail(@PathVariable Long id, Model model, Authentication auth) {
        model.addAttribute("product", productService.getProductById(id));
        addCartCount(model, auth);
        return "product/detail";
    }

    // FIX: duplicated helper — avoids injecting HomeController while keeping the
    // anonymous-user guard in one place per controller
    private void addCartCount(Model model, Authentication auth) {
        if (auth != null && auth.isAuthenticated()
                && !"anonymousUser".equals(auth.getPrincipal())) {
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
