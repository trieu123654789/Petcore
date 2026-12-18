package com.petcore.controller;

import com.petcore.dto.request.OrderRequest;
import com.petcore.dto.response.ApiResponse;
import com.petcore.entity.Order;
import com.petcore.service.OrderService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/orders")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;

    private Long getCurrentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? (Long) auth.getDetails() : null;
    }

    @PostMapping
    public ResponseEntity<ApiResponse<Order>> placeOrder(@Valid @RequestBody OrderRequest req) {
        return ResponseEntity.ok(orderService.placeOrder(getCurrentUserId(), req));
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<Order>>> getOrders() {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getOrdersByUser(getCurrentUserId())));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<Order>> getOrder(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getOrderById(id, getCurrentUserId())));
    }

    @PostMapping("/{id}/cancel")
    public ResponseEntity<ApiResponse<Void>> cancelOrder(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.cancelOrder(id, getCurrentUserId()));
    }
}
