package com.example.ecommerce.controller;

import com.example.ecommerce.model.Order;
import com.example.ecommerce.model.Product;
import com.example.ecommerce.service.OrderService;
import com.example.ecommerce.service.ProductService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final ProductService productService;
    private final OrderService orderService;

    // ------------------------------------------------------------------ //
    //  Dashboard
    // ------------------------------------------------------------------ //

    @GetMapping
    public String dashboard(Model model) {
        model.addAttribute("totalProducts", productService.getAllProducts().size());
        model.addAttribute("totalOrders", orderService.getAllOrders().size());
        model.addAttribute("recentOrders", orderService.getAllOrders()
                .stream().limit(5).toList());
        return "admin/dashboard";
    }

    // ------------------------------------------------------------------ //
    //  Product management
    // ------------------------------------------------------------------ //

    @GetMapping("/products")
    public String manageProducts(Model model) {
        model.addAttribute("products", productService.getAllProducts());
        return "admin/products";
    }

    @GetMapping("/products/add")
    public String addProductForm(Model model) {
        model.addAttribute("product", new Product());
        return "admin/add-product";
    }

    /**
     * Handles both CREATE (id == null) and UPDATE (id != null) via a single
     * endpoint — the view binds the hidden {@code id} field automatically.
     */
    @PostMapping("/products/save")
    public String saveProduct(@ModelAttribute Product product, RedirectAttributes ra) {
        // FIX: validate that price and name are present before saving
        if (product.getName() == null || product.getName().isBlank()) {
            ra.addFlashAttribute("error", "Product name is required.");
            return "redirect:/admin/products/add";
        }
        if (product.getPrice() == null) {
            ra.addFlashAttribute("error", "Product price is required.");
            return "redirect:/admin/products/add";
        }
        productService.saveProduct(product);
        ra.addFlashAttribute("success", "Product saved successfully!");
        return "redirect:/admin/products";
    }

    @GetMapping("/products/edit/{id}")
    public String editProductForm(@PathVariable Long id, Model model) {
        model.addAttribute("product", productService.getProductById(id));
        return "admin/add-product";
    }

    @PostMapping("/products/addstock/{id}")
    public String addStock(@PathVariable Long id,
                           @RequestParam int amount,
                           RedirectAttributes ra) {
        // FIX: reject non-positive stock increments
        if (amount <= 0) {
            ra.addFlashAttribute("error", "Stock amount must be greater than zero.");
            return "redirect:/admin/products";
        }
        productService.addStock(id, amount);
        ra.addFlashAttribute("success", "Stock updated successfully!");
        return "redirect:/admin/products";
    }

    @PostMapping("/products/delete/{id}")
    public String deleteProduct(@PathVariable Long id, RedirectAttributes ra) {
        productService.deleteProduct(id);
        ra.addFlashAttribute("success", "Product deleted.");
        return "redirect:/admin/products";
    }

    // ------------------------------------------------------------------ //
    //  Order management
    // ------------------------------------------------------------------ //

    @GetMapping("/orders")
    public String allOrders(Model model) {
        model.addAttribute("orders", orderService.getAllOrders());
        model.addAttribute("statuses", Order.OrderStatus.values()); // FIX: pass statuses to view
        return "admin/orders";
    }

    /**
     * FIX: Missing endpoint — allows admin to update an order's status
     * (e.g., PENDING → CONFIRMED → SHIPPED → DELIVERED / CANCELLED).
     */
    @PostMapping("/orders/{id}/status")
    public String updateOrderStatus(@PathVariable Long id,
                                    @RequestParam Order.OrderStatus status,
                                    RedirectAttributes ra) {
        orderService.updateOrderStatus(id, status);
        ra.addFlashAttribute("success", "Order #" + id + " status updated to " + status + ".");
        return "redirect:/admin/orders";
    }
}
