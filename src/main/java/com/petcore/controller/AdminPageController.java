package com.petcore.controller;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/admin")
public class AdminPageController {

    @GetMapping("")
    public String redirectToDashboard() {
        return "redirect:/admin/dashboard";
    }

    @GetMapping("/login")
    public String loginPage() {
        return "admin/login";
    }

    @GetMapping("/dashboard")
    public String dashboardPage() {
        return "admin/dashboard";
    }

    @GetMapping("/products")
    public String productsPage() {
        return "admin/products";
    }

    @GetMapping("/categories")
    public String categoriesPage() {
        return "admin/categories";
    }

    @GetMapping("/brands")
    public String brandsPage() {
        return "admin/brands";
    }

    @GetMapping("/orders")
    public String ordersPage() {
        return "admin/orders";
    }

    @GetMapping("/users")
    public String usersPage() {
        return "admin/users";
    }

    @GetMapping("/rag")
    public String ragPage() {
        return "admin/rag";
    }

    @GetMapping("/stats")
    public String statsPage() {
        return "admin/stats";
    }

    @GetMapping("/care-schedules")
    public String careSchedulesPage() {
        return "admin/care-schedules";
    }

    @GetMapping("/shipping")
    public String shippingPage() {
        return "admin/shipping";
    }

    @GetMapping("/coupons")
    public String couponsPage() {
        return "admin/coupons";
    }

    @GetMapping("/reviews")
    public String reviewsPage() {
        return "admin/reviews";
    }

    @GetMapping("/notifications")
    public String notificationsPage() {
        return "admin/notifications";
    }
}
