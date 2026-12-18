package com.petcore.controller;

import com.petcore.dto.response.ApiResponse;
import com.petcore.entity.*;
import com.petcore.exception.ResourceNotFoundException;
import com.petcore.service.*;
import com.petcore.repository.ProductImageRepository;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final UserService userService;
    private final ProductService productService;
    private final OrderService orderService;
    private final RAGService ragService;
    private final StatsService statsService;
    private final CategoryService categoryService;
    private final BrandService brandService;
    private final ShippingPartnerService shippingPartnerService;
    private final CareScheduleService careScheduleService;
    private final ProductImageRepository productImageRepository;
    private final CouponService couponService;
    private final ProductReviewService productReviewService;
    private final ExportService exportService;
    private final NotificationService notificationService;
    private final PaymentService paymentService;

    private Long getCurrentUserId() {
        var auth = org.springframework.security.core.context.SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? (Long) auth.getDetails() : null;
    }

    @GetMapping("/users")
    public ResponseEntity<ApiResponse<List<User>>> listUsers() {
        return ResponseEntity.ok(ApiResponse.ok(userService.getAllUsers()));
    }

    @PutMapping("/users/{userId}/status")
    public ResponseEntity<ApiResponse<?>> toggleUserStatus(@PathVariable Long userId) {
        return ResponseEntity.ok(userService.toggleUserStatus(userId));
    }

    @PutMapping("/users/{userId}/role")
    public ResponseEntity<ApiResponse<Void>> changeUserRole(@PathVariable Long userId, @RequestBody Map<String, String> body) {
        String roleCode = body.get("role");
        userService.changeRole(userId, roleCode);
        return ResponseEntity.ok(ApiResponse.ok("Role updated", null));
    }

    @PostMapping("/products")
    public ResponseEntity<ApiResponse<Product>> createProduct(@Valid @RequestBody Product product) {
        Product created = productService.createProduct(product);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Product created", created));
    }

    @PutMapping("/products/{id}")
    public ResponseEntity<ApiResponse<Product>> updateProduct(@PathVariable Long id, @Valid @RequestBody Product product) {
        Product updated = productService.updateProduct(id, product);
        return ResponseEntity.ok(ApiResponse.ok("Product updated", updated));
    }

    @DeleteMapping("/products/{id}")
    public ResponseEntity<ApiResponse<Void>> deactivateProduct(@PathVariable Long id) {
        productService.deactivateProduct(id);
        return ResponseEntity.ok(ApiResponse.ok("Product deactivated", null));
    }

    @PostMapping("/categories")
    public ResponseEntity<ApiResponse<Category>> createCategory(@Valid @RequestBody Category category) {
        Category created = categoryService.create(category);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Category created", created));
    }

    @PutMapping("/categories/{id}")
    public ResponseEntity<ApiResponse<Category>> updateCategory(@PathVariable Long id, @Valid @RequestBody Category category) {
        Category updated = categoryService.update(id, category);
        return ResponseEntity.ok(ApiResponse.ok("Category updated", updated));
    }

    @DeleteMapping("/categories/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCategory(@PathVariable Long id) {
        categoryService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Category deleted", null));
    }

    @PostMapping("/brands")
    public ResponseEntity<ApiResponse<Brand>> createBrand(@Valid @RequestBody Brand brand) {
        Brand created = brandService.create(brand);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Brand created", created));
    }

    @PutMapping("/brands/{id}")
    public ResponseEntity<ApiResponse<Brand>> updateBrand(@PathVariable Long id, @Valid @RequestBody Brand brand) {
        Brand updated = brandService.update(id, brand);
        return ResponseEntity.ok(ApiResponse.ok("Brand updated", updated));
    }

    @DeleteMapping("/brands/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteBrand(@PathVariable Long id) {
        brandService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Brand deleted", null));
    }

    @GetMapping("/shipping-partners")
    public ResponseEntity<ApiResponse<List<ShippingPartner>>> listShippingPartners() {
        return ResponseEntity.ok(ApiResponse.ok(shippingPartnerService.getAll()));
    }

    @PostMapping("/shipping-partners")
    public ResponseEntity<ApiResponse<ShippingPartner>> createShippingPartner(@Valid @RequestBody ShippingPartner partner) {
        ShippingPartner created = shippingPartnerService.create(partner);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Shipping partner created", created));
    }

    @PutMapping("/shipping-partners/{id}")
    public ResponseEntity<ApiResponse<ShippingPartner>> updateShippingPartner(@PathVariable Long id, @Valid @RequestBody ShippingPartner partner) {
        ShippingPartner updated = shippingPartnerService.update(id, partner);
        return ResponseEntity.ok(ApiResponse.ok("Shipping partner updated", updated));
    }

    @DeleteMapping("/shipping-partners/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteShippingPartner(@PathVariable Long id) {
        shippingPartnerService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Shipping partner deleted", null));
    }

    @GetMapping("/care-schedules")
    public ResponseEntity<ApiResponse<List<CareSchedule>>> listAllCareSchedules() {
        return ResponseEntity.ok(ApiResponse.ok(careScheduleService.getAllSchedules()));
    }

    @GetMapping("/orders")
    public ResponseEntity<ApiResponse<List<Order>>> listAllOrders() {
        return ResponseEntity.ok(ApiResponse.ok(orderService.getAllBankTransferOrdersSorted()));
    }

    @GetMapping("/orders/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getOrderDetail(@PathVariable Long id) {
        Order order = orderService.getOrderByIdAdmin(id);
        Map<String, Object> data = new java.util.LinkedHashMap<>();
        data.put("orderId", order.getOrderId());
        data.put("userId", order.getUser() != null ? order.getUser().getUserId() : null);
        data.put("shippingAddress", order.getShippingAddress());
        data.put("paymentMethod", order.getPaymentMethod());
        data.put("totalAmount", order.getTotalAmount());
        data.put("status", order.getStatus());
        data.put("createdAt", order.getCreatedAt());
        data.put("paymentStatus", order.getPaymentStatus());
        data.put("customerConfirmedAt", order.getCustomerConfirmedAt());
        data.put("confirmedAt", order.getConfirmedAt());
        data.put("items", order.getOrderItems().stream().map(item -> {
            Map<String, Object> m = new java.util.LinkedHashMap<>();
            m.put("orderItemId", item.getOrderItemId());
            m.put("productId", item.getProduct() != null ? item.getProduct().getProductId() : null);
            m.put("productName", item.getProduct() != null ? item.getProduct().getName() : null);
            m.put("quantity", item.getQuantity());
            m.put("price", item.getUnitPrice() != null ? item.getUnitPrice() : (item.getProduct() != null ? item.getProduct().getPrice() : null));
            return m;
        }).toList());
        return ResponseEntity.ok(ApiResponse.ok(data));
    }

    @PutMapping("/orders/{id}/status")
    public ResponseEntity<ApiResponse<Void>> updateOrderStatus(
            @PathVariable Long id,
            @RequestBody Map<String, String> body) {
        ApiResponse<Void> result = orderService.updateOrderStatus(id, body.get("status"));
        if (!result.isSuccess()) {
            return ResponseEntity.badRequest().body(result);
        }
        return ResponseEntity.ok(ApiResponse.ok("Order status updated", null));
    }

    @PutMapping("/orders/{id}/confirm-payment")
    public ResponseEntity<ApiResponse<Void>> confirmPayment(@PathVariable Long id) {
        return ResponseEntity.ok(paymentService.confirmPayment(id, getCurrentUserId()));
    }

    @PutMapping("/orders/{id}/restore")
    public ResponseEntity<ApiResponse<Void>> restoreExpiredOrder(@PathVariable Long id) {
        return ResponseEntity.ok(orderService.restoreExpiredOrder(id, getCurrentUserId()));
    }

    @GetMapping("/documents")
    public ResponseEntity<ApiResponse<List<KnowledgeDocument>>> listDocuments() {
        return ResponseEntity.ok(ApiResponse.ok(ragService.getDocuments()));
    }

    @PostMapping("/documents")
    public ResponseEntity<ApiResponse<KnowledgeDocument>> uploadDocument(@RequestBody Map<String, String> body) {
        KnowledgeDocument doc = ragService.uploadDocument(
                body.get("title"), body.get("content"), getCurrentUserId());
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Document uploaded", doc));
    }

    @PostMapping("/documents/{id}/process")
    public ResponseEntity<ApiResponse<Void>> processDocument(@PathVariable Long id) {
        ragService.processDocument(id);
        return ResponseEntity.ok(ApiResponse.ok("Document processing initiated", null));
    }

    @DeleteMapping("/documents/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteDocument(@PathVariable Long id) {
        ragService.deleteDocument(id);
        return ResponseEntity.ok(ApiResponse.ok("Document deleted", null));
    }

    @GetMapping("/stats/revenue")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getRevenue(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        if (from == null) from = LocalDate.now().minusMonths(1);
        if (to == null) to = LocalDate.now();
        return ResponseEntity.ok(ApiResponse.ok(statsService.getRevenue(from, to)));
    }

    @GetMapping("/stats/revenue-daily")
    public ResponseEntity<ApiResponse<List<Map<String, Object>>>> getDailyRevenue(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        if (from == null) from = LocalDate.now().minusMonths(1);
        if (to == null) to = LocalDate.now();
        return ResponseEntity.ok(ApiResponse.ok(statsService.getDailyRevenue(from, to)));
    }

    @GetMapping("/stats/top-products")
    public ResponseEntity<ApiResponse<List>> getTopProducts(
            @RequestParam(defaultValue = "10") int limit,
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        if (from == null) from = LocalDate.now().minusMonths(1);
        if (to == null) to = LocalDate.now();
        return ResponseEntity.ok(ApiResponse.ok(statsService.getTopProducts(limit, from, to)));
    }

    @GetMapping("/stats/order-counts")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getOrderCounts(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        if (from == null) from = LocalDate.now().minusMonths(1);
        if (to == null) to = LocalDate.now();
        Map<String, Long> counts = statsService.getOrderStatusCounts(from, to);
        return ResponseEntity.ok(ApiResponse.ok(new java.util.HashMap<>(counts)));
    }

    @GetMapping("/stats/new-users")
    public ResponseEntity<ApiResponse<Long>> getNewUsers(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        if (from == null) from = LocalDate.now().minusMonths(1);
        if (to == null) to = LocalDate.now();
        return ResponseEntity.ok(ApiResponse.ok(statsService.getNewUsers(from, to)));
    }

    @GetMapping("/stats/chatbot")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getChatbotStats(
            @RequestParam(required = false) LocalDate from,
            @RequestParam(required = false) LocalDate to) {
        if (from == null) from = LocalDate.now().minusMonths(1);
        if (to == null) to = LocalDate.now();
        return ResponseEntity.ok(ApiResponse.ok(statsService.getChatbotStats(from, to)));
    }

    @GetMapping("/stats/low-stock")
    public ResponseEntity<ApiResponse<List<Product>>> getLowStock(
            @RequestParam(defaultValue = "10") int threshold) {
        return ResponseEntity.ok(ApiResponse.ok(productService.getLowStockProducts(threshold)));
    }

    @GetMapping("/products/{productId}/images")
    public ResponseEntity<ApiResponse<List<ProductImage>>> getProductImages(@PathVariable Long productId) {
        List<ProductImage> images = productImageRepository.findByProductProductIdOrderBySortOrderAsc(productId);
        return ResponseEntity.ok(ApiResponse.ok(images));
    }

    @PostMapping("/products/{productId}/images")
    public ResponseEntity<ApiResponse<ProductImage>> addProductImage(
            @PathVariable Long productId,
            @RequestBody Map<String, Object> body) {
        Product product = productService.getProductById(productId);
        ProductImage image = new ProductImage();
        image.setProduct(product);
        image.setImageUrl((String) body.get("imageUrl"));
        image.setSortOrder(body.containsKey("sortOrder") ? (Integer) body.get("sortOrder") : 0);
        image.setIsPrimary(Boolean.TRUE.equals(body.get("isPrimary")));
        if (Boolean.TRUE.equals(image.getIsPrimary())) {
            productImageRepository.findByProductProductIdOrderBySortOrderAsc(productId)
                    .forEach(img -> { img.setIsPrimary(false); productImageRepository.save(img); });
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.ok("Image added", productImageRepository.save(image)));
    }

    @PutMapping("/product-images/{imageId}")
    public ResponseEntity<ApiResponse<ProductImage>> updateProductImage(
            @PathVariable Long imageId,
            @RequestBody Map<String, Object> body) {
        ProductImage image = productImageRepository.findById(imageId)
                .orElseThrow(() -> new ResourceNotFoundException("ProductImage", imageId));
        if (body.containsKey("imageUrl")) image.setImageUrl((String) body.get("imageUrl"));
        if (body.containsKey("sortOrder")) image.setSortOrder((Integer) body.get("sortOrder"));
        if (body.containsKey("isPrimary") && Boolean.TRUE.equals(body.get("isPrimary"))) {
            Long productId = image.getProduct().getProductId();
            productImageRepository.findByProductProductIdOrderBySortOrderAsc(productId)
                    .forEach(img -> { img.setIsPrimary(false); productImageRepository.save(img); });
            image.setIsPrimary(true);
        }
        return ResponseEntity.ok(ApiResponse.ok("Image updated", productImageRepository.save(image)));
    }

    @DeleteMapping("/product-images/{imageId}")
    public ResponseEntity<ApiResponse<Void>> deleteProductImage(@PathVariable Long imageId) {
        productImageRepository.deleteById(imageId);
        return ResponseEntity.ok(ApiResponse.ok("Image deleted", null));
    }

    @DeleteMapping("/products/{productId}/images")
    public ResponseEntity<ApiResponse<Void>> deleteAllProductImages(@PathVariable Long productId) {
        productImageRepository.deleteByProductProductId(productId);
        return ResponseEntity.ok(ApiResponse.ok("All images deleted", null));
    }

    @GetMapping("/coupons")
    public ResponseEntity<ApiResponse<List<Coupon>>> listCoupons() {
        return ResponseEntity.ok(ApiResponse.ok(couponService.getAll()));
    }

    @PostMapping("/coupons")
    public ResponseEntity<ApiResponse<Coupon>> createCoupon(@Valid @RequestBody Coupon coupon) {
        Coupon created = couponService.create(coupon);
        return ResponseEntity.status(HttpStatus.CREATED).body(ApiResponse.ok("Coupon created", created));
    }

    @PutMapping("/coupons/{id}")
    public ResponseEntity<ApiResponse<Coupon>> updateCoupon(@PathVariable Long id, @Valid @RequestBody Coupon coupon) {
        Coupon updated = couponService.update(id, coupon);
        return ResponseEntity.ok(ApiResponse.ok("Coupon updated", updated));
    }

    @DeleteMapping("/coupons/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteCoupon(@PathVariable Long id) {
        couponService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Coupon deleted", null));
    }

    @PutMapping("/coupons/{id}/toggle")
    public ResponseEntity<ApiResponse<Void>> toggleCoupon(@PathVariable Long id) {
        couponService.toggleActive(id);
        return ResponseEntity.ok(ApiResponse.ok("Coupon toggled", null));
    }

    @PostMapping("/coupons/validate")
    public ResponseEntity<ApiResponse<Map<String, Object>>> validateCoupon(@RequestBody Map<String, Object> body) {
        String code = (String) body.get("code");
        BigDecimal orderAmount = new BigDecimal(body.get("orderAmount").toString());
        BigDecimal discount = couponService.validateAndCalculateDiscount(code, orderAmount);
        return ResponseEntity.ok(ApiResponse.ok("Coupon valid", Map.of("discount", discount)));
    }

    @GetMapping("/reviews")
    public ResponseEntity<ApiResponse<List<ProductReview>>> listAllReviews() {
        return ResponseEntity.ok(ApiResponse.ok(productReviewService.getAll()));
    }

    @PutMapping("/reviews/{id}/approve")
    public ResponseEntity<ApiResponse<Void>> approveReview(@PathVariable Long id) {
        productReviewService.updateStatus(id, "APPROVED");
        return ResponseEntity.ok(ApiResponse.ok("Review approved", null));
    }

    @PutMapping("/reviews/{id}/reject")
    public ResponseEntity<ApiResponse<Void>> rejectReview(@PathVariable Long id) {
        productReviewService.updateStatus(id, "REJECTED");
        return ResponseEntity.ok(ApiResponse.ok("Review rejected", null));
    }

    @DeleteMapping("/reviews/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteReview(@PathVariable Long id) {
        productReviewService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Review deleted", null));
    }

    @GetMapping("/orders/export/excel")
    public ResponseEntity<byte[]> exportOrdersExcel() {
        try {
            byte[] data = exportService.exportOrdersToExcel();
            return org.springframework.http.ResponseEntity.ok()
                    .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=don-hang-petcore.xlsx")
                    .contentType(org.springframework.http.MediaType.APPLICATION_OCTET_STREAM)
                    .body(data);
        } catch (Exception e) {
            return org.springframework.http.ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/orders/export/pdf")
    public ResponseEntity<byte[]> exportOrdersPdf() {
        try {
            byte[] data = exportService.exportOrdersToPdf();
            return org.springframework.http.ResponseEntity.ok()
                    .header(org.springframework.http.HttpHeaders.CONTENT_DISPOSITION, "attachment;filename=don-hang-petcore.pdf")
                    .contentType(org.springframework.http.MediaType.APPLICATION_PDF)
                    .body(data);
        } catch (Exception e) {
            return org.springframework.http.ResponseEntity.internalServerError().build();
        }
    }

    @GetMapping("/notifications")
    public ResponseEntity<ApiResponse<List<Notification>>> listAllNotifications() {
        return ResponseEntity.ok(ApiResponse.ok(notificationService.getAll()));
    }

    @DeleteMapping("/notifications/{id}")
    public ResponseEntity<ApiResponse<Void>> deleteNotification(@PathVariable Long id) {
        notificationService.delete(id);
        return ResponseEntity.ok(ApiResponse.ok("Deleted", null));
    }

    @PostMapping("/notifications/send")
    public ResponseEntity<ApiResponse<Void>> sendNotification(@RequestBody Map<String, Object> body) {
        Long userId = Long.valueOf(body.get("userId").toString());
        String title = (String) body.get("title");
        String message = (String) body.get("message");
        String type = (String) body.getOrDefault("type", "SYSTEM");
        String linkUrl = (String) body.get("linkUrl");
        User user = userService.getUserById(userId);
        notificationService.create(user, title, message, type, linkUrl);
        return ResponseEntity.ok(ApiResponse.ok("Notification sent", null));
    }
}
