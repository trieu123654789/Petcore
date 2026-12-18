package com.petcore.controller;

import com.petcore.entity.Wishlist;
import com.petcore.service.WishlistService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/wishlist")
public class WishlistController {
    @Autowired private WishlistService wishlistService;

    private Long getCurrentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? (Long) auth.getDetails() : null;
    }

    @GetMapping
    public ResponseEntity<?> getWishlist() {
        Long userId = getCurrentUserId();
        if (userId == null) return ResponseEntity.status(401).body(Map.of("success", false, "message", "Unauthorized"));
        List<Wishlist> items = wishlistService.getUserWishlist(userId);
        List<Map<String, Object>> data = items.stream().map(w -> {
            Map<String, Object> m = new HashMap<>();
            m.put("wishlistId", w.getWishlistId());
            m.put("productId", w.getProduct().getProductId());
            m.put("name", w.getProduct().getName());
            m.put("price", w.getProduct().getPrice());
            m.put("imageUrl", w.getProduct().getImageUrl());
            return m;
        }).collect(Collectors.toList());
        return ResponseEntity.ok(Map.of("success", true, "data", data));
    }

    @PostMapping("/{productId}")
    public ResponseEntity<?> addToWishlist(@PathVariable Long productId) {
        Long userId = getCurrentUserId();
        if (userId == null) return ResponseEntity.status(401).body(Map.of("success", false, "message", "Unauthorized"));
        try {
            wishlistService.addToWishlist(userId, productId);
            return ResponseEntity.ok(Map.of("success", true, "message", "Đã thêm vào danh sách yêu thích"));
        } catch (RuntimeException e) {
            return ResponseEntity.ok(Map.of("success", true, "message", "Sản phẩm đã có trong danh sách yêu thích"));
        }
    }

    @DeleteMapping("/{productId}")
    public ResponseEntity<?> removeFromWishlist(@PathVariable Long productId) {
        Long userId = getCurrentUserId();
        if (userId == null) return ResponseEntity.status(401).body(Map.of("success", false, "message", "Unauthorized"));
        wishlistService.removeFromWishlist(userId, productId);
        return ResponseEntity.ok(Map.of("success", true, "message", "Đã xóa khỏi danh sách yêu thích"));
    }

    @GetMapping("/check/{productId}")
    public ResponseEntity<?> checkWishlist(@PathVariable Long productId) {
        Long userId = getCurrentUserId();
        if (userId == null) return ResponseEntity.status(401).body(Map.of("success", false, "message", "Unauthorized"));
        boolean inWishlist = wishlistService.isInWishlist(userId, productId);
        return ResponseEntity.ok(Map.of("success", true, "data", Map.of("inWishlist", inWishlist)));
    }
}
