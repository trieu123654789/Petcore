package com.petcore.controller;

import com.petcore.dto.response.ApiResponse;
import com.petcore.entity.Brand;
import com.petcore.entity.Category;
import com.petcore.entity.Product;
import com.petcore.entity.ProductReview;
import com.petcore.entity.ShippingPartner;
import com.petcore.entity.User;
import com.petcore.security.JwtTokenProvider;
import com.petcore.service.OrderService;
import com.petcore.service.ProductService;
import com.petcore.service.ProductReviewService;
import com.petcore.service.ShippingPartnerService;
import com.petcore.service.UserService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;
    private final ShippingPartnerService shippingPartnerService;
    private final ProductReviewService productReviewService;
    private final UserService userService;
    private final OrderService orderService;
    private final JwtTokenProvider jwtTokenProvider;

    @GetMapping("/products")
    public ResponseEntity<ApiResponse<List<Product>>> getProducts(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long brandId,
            @RequestParam(required = false) String targetSpecies,
            @RequestParam(required = false) java.math.BigDecimal minPrice,
            @RequestParam(required = false) java.math.BigDecimal maxPrice,
            @RequestParam(required = false) String sort) {
        return ResponseEntity.ok(ApiResponse.ok(productService.getAllProducts(keyword, categoryId, brandId, targetSpecies, minPrice, maxPrice, sort)));
    }

    @GetMapping("/products/{id}")
    public ResponseEntity<ApiResponse<Product>> getProduct(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.ok(productService.getProductById(id)));
    }

    @GetMapping("/categories")
    public ResponseEntity<ApiResponse<List<Category>>> getCategories() {
        return ResponseEntity.ok(ApiResponse.ok(productService.getCategories()));
    }

    @GetMapping("/brands")
    public ResponseEntity<ApiResponse<List<Brand>>> getBrands() {
        return ResponseEntity.ok(ApiResponse.ok(productService.getBrands()));
    }

    @GetMapping("/shipping-partners")
    public ResponseEntity<ApiResponse<List<ShippingPartner>>> getShippingPartners() {
        return ResponseEntity.ok(ApiResponse.ok(shippingPartnerService.getAll()));
    }

    @PostMapping("/products/{productId}/reviews")
    public ResponseEntity<ApiResponse<ProductReview>> submitReview(
            @PathVariable Long productId,
            @RequestBody Map<String, Object> body,
            @RequestHeader(value = "Authorization", required = false) String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Bearer ")) {
            return ResponseEntity.status(401).body(ApiResponse.error("Vui lòng đăng nhập để đánh giá"));
        }
        Long userId = getCurrentUserId(authHeader);
        if (userId == null) {
            return ResponseEntity.status(401).body(ApiResponse.error("Token không hợp lệ"));
        }
        User user = userService.getUserById(userId);
        Product product = productService.getProductById(productId);
        Integer rating = (Integer) body.get("rating");
        String comment = (String) body.get("comment");
        if (rating == null || rating < 1 || rating > 5) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Đánh giá phải từ 1 đến 5 sao"));
        }
        if (productReviewService.hasUserReviewed(userId, productId)) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Bạn đã đánh giá sản phẩm này rồi"));
        }
        boolean hasPurchased = orderService.hasUserPurchasedProduct(userId, productId);
        if (!hasPurchased) {
            return ResponseEntity.badRequest().body(ApiResponse.error("Chỉ có thể đánh giá sản phẩm đã mua"));
        }
        ProductReview review = productReviewService.create(user, product, rating, comment);
        return ResponseEntity.ok(ApiResponse.ok("Đánh giá đã được gửi, chờ duyệt", review));
    }

    private Long getCurrentUserId(String authHeader) {
        try {
            String token = authHeader.substring(7);
            return jwtTokenProvider.getUserIdFromToken(token);
        } catch (Exception e) {
            return null;
        }
    }
}
