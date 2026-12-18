package com.petcore.controller;

import com.petcore.dto.request.CartItemRequest;
import com.petcore.dto.response.ApiResponse;
import com.petcore.dto.response.CartResponse;
import com.petcore.service.CartService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/cart")
@RequiredArgsConstructor
public class CartController {

    private final CartService cartService;

    private Long getCurrentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? (Long) auth.getDetails() : null;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<CartResponse>> getCart() {
        return ResponseEntity.ok(ApiResponse.ok(cartService.getCart(getCurrentUserId())));
    }

    @PostMapping("/items")
    public ResponseEntity<ApiResponse<Void>> addItem(@Valid @RequestBody CartItemRequest req) {
        return ResponseEntity.ok(cartService.addItem(getCurrentUserId(), req));
    }

    @PutMapping("/items/{cartItemId}")
    public ResponseEntity<ApiResponse<Void>> updateItem(@PathVariable Long cartItemId, @RequestBody Map<String, Integer> body) {
        return ResponseEntity.ok(cartService.updateItemQuantity(getCurrentUserId(), cartItemId, body.get("quantity")));
    }

    @DeleteMapping("/items/{cartItemId}")
    public ResponseEntity<ApiResponse<Void>> removeItem(@PathVariable Long cartItemId) {
        return ResponseEntity.ok(cartService.removeItem(getCurrentUserId(), cartItemId));
    }

    @DeleteMapping
    public ResponseEntity<ApiResponse<Void>> clearCart() {
        cartService.clearCart(getCurrentUserId());
        return ResponseEntity.ok(ApiResponse.ok("Đã xóa giỏ hàng", null));
    }
}
