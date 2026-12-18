package com.petcore.controller;

import com.petcore.dto.response.ApiResponse;
import com.petcore.entity.ProductReview;
import com.petcore.repository.ProductRepository;
import com.petcore.repository.ChatMessageRepository;
import com.petcore.repository.OrderRepository;
import com.petcore.service.CouponService;
import com.petcore.service.ProductReviewService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicController {

    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final ChatMessageRepository chatMessageRepository;
    private final ProductReviewService productReviewService;
    private final CouponService couponService;

    @GetMapping("/stats")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getPublicStats() {
        long customers = orderRepository.countDistinctUsersWithOrders();
        long products = productRepository.countByStatus("ACTIVE");
        Double avgRating = chatMessageRepository.getAverageRatingScore();
        if (avgRating == null) {
            avgRating = 4.9;
        }

        Map<String, Object> stats = new HashMap<>();
        stats.put("customers", customers);
        stats.put("products", products);
        stats.put("rating", avgRating);

        return ResponseEntity.ok(ApiResponse.ok(stats));
    }

    @GetMapping("/products/{productId}/reviews")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getProductReviews(@PathVariable Long productId) {
        List<ProductReview> reviews = productReviewService.getApprovedByProductId(productId);
        double avgRating = productReviewService.getAverageRating(productId);
        long count = productReviewService.getApprovedCount(productId);
        Map<String, Object> data = new HashMap<>();
        data.put("reviews", reviews);
        data.put("averageRating", avgRating);
        data.put("count", count);
        return ResponseEntity.ok(ApiResponse.ok(data));
    }

    @PostMapping("/coupons/validate")
    public ResponseEntity<ApiResponse<Map<String, Object>>> validateCoupon(@RequestBody Map<String, Object> body) {
        String code = (String) body.get("code");
        BigDecimal orderAmount = new BigDecimal(body.get("orderAmount").toString());
        BigDecimal discount = couponService.validateAndCalculateDiscount(code, orderAmount);
        return ResponseEntity.ok(ApiResponse.ok("Coupon valid", Map.of("discount", discount)));
    }
}
