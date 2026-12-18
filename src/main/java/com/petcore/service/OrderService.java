package com.petcore.service;

import com.petcore.dto.request.OrderRequest;
import com.petcore.dto.response.ApiResponse;
import com.petcore.entity.*;
import com.petcore.exception.ResourceNotFoundException;
import com.petcore.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@Service
@RequiredArgsConstructor
public class OrderService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final CartRepository cartRepository;
    private final CartItemRepository cartItemRepository;
    private final ProductRepository productRepository;
    private final UserRepository userRepository;
    private final ShippingPartnerRepository shippingPartnerRepository;
    private final CouponService couponService;
    private final NotificationService notificationService;

    @Transactional
    public ApiResponse<Order> placeOrder(Long userId, OrderRequest req) {
        Cart cart = cartRepository.findByUserUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Cart", userId));
        List<CartItem> cartItems = cartItemRepository.findByCartCartId(cart.getCartId());
        if (cartItems.isEmpty()) {
            return ApiResponse.error("Giỏ hàng trống");
        }
        Map<Long, Product> lockedProducts = new LinkedHashMap<>();
        for (CartItem ci : cartItems) {
            Product p = productRepository.findByIdWithPessimisticLock(ci.getProduct().getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", ci.getProduct().getProductId()));
            if (p.getStockQuantity() < ci.getQuantity()) {
                return ApiResponse.error("Sản phẩm \"" + p.getName() + "\" không đủ hàng (còn " + p.getStockQuantity() + ")");
            }
            lockedProducts.put(p.getProductId(), p);
        }
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User", userId));
        Order order = new Order();
        order.setUser(user);
        order.setShippingAddress(req.getShippingAddress());
        order.setPaymentMethod(req.getPaymentMethodCode());
        order.setStatus("PENDING");
        order.setCreatedAt(LocalDateTime.now());
        if ("BANK_TRANSFER".equals(req.getPaymentMethodCode())) {
            order.setPaymentStatus("UNPAID");
        }
        if (req.getShippingPartnerId() != null) {
            ShippingPartner sp = shippingPartnerRepository.findById(req.getShippingPartnerId()).orElse(null);
            order.setShippingPartner(sp);           }
        BigDecimal total = BigDecimal.ZERO;
        for (CartItem ci : cartItems) {
            total = total.add(ci.getPriceAtAdd().multiply(BigDecimal.valueOf(ci.getQuantity())));
        }
        BigDecimal discount = BigDecimal.ZERO;
        Coupon appliedCoupon = null;
        if (req.getCouponCode() != null && !req.getCouponCode().isBlank()) {
            try {
                discount = couponService.validateAndCalculateDiscount(req.getCouponCode(), total);
                appliedCoupon = couponService.getByCode(req.getCouponCode());
            } catch (RuntimeException e) {
                return ApiResponse.error("Mã giảm giá: " + e.getMessage());
            }
        }
        order.setTotalAmount(total.subtract(discount));
        order = orderRepository.save(order);
        if ("BANK_TRANSFER".equals(order.getPaymentMethod())) {
            order.setOrderCode("PC-" + order.getOrderId());
            orderRepository.save(order);
        }
        List<OrderItem> orderItems = new ArrayList<>();
        for (CartItem ci : cartItems) {
            OrderItem oi = new OrderItem();
            oi.setOrder(order);
            oi.setProduct(ci.getProduct());
            oi.setQuantity(ci.getQuantity());
            oi.setUnitPrice(ci.getPriceAtAdd());
            orderItems.add(orderItemRepository.save(oi));
            Product p = lockedProducts.get(ci.getProduct().getProductId());
            p.setStockQuantity(p.getStockQuantity() - ci.getQuantity());
            productRepository.save(p);
        }
        order.setOrderItems(orderItems);
        if (appliedCoupon != null) {
            try {
                couponService.incrementUsage(appliedCoupon.getCouponId());
            } catch (Exception ignored) {}
        }
        cartItemRepository.deleteByCartCartId(cart.getCartId());
        notificationService.create(user,
                "Đơn hàng #" + order.getOrderId() + " đã được tiếp nhận",
                "Cảm ơn bạn đã đặt hàng. Đơn hàng đang chờ xác nhận.",
                "ORDER",
                "orders.html");
        return ApiResponse.ok("Đặt hàng thành công", order);
    }

    public List<Order> getOrdersByUser(Long userId) {
        return getOrdersByUserId(userId);
    }

    @Transactional(readOnly = true)
    public Order getOrderById(Long orderId, Long userId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        if (!order.getUser().getUserId().equals(userId)) {
            throw new org.springframework.security.access.AccessDeniedException("Không có quyền truy cập đơn hàng này");
        }
        order.getOrderItems().size();
        return order;
    }

    @Transactional(readOnly = true)
    public Order getOrderByIdAdmin(Long orderId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        order.getOrderItems().size();
        return order;
    }

    @Transactional(readOnly = true)
    public List<Order> getOrdersByUserId(Long userId) {
        return orderRepository.findByUserUserIdOrderByCreatedAtDesc(userId);
    }

    @Transactional
    public ApiResponse<Void> cancelOrder(Long orderId, Long userId) {
        Order order = orderRepository.findByIdWithPessimisticLock(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        if (!order.getUser().getUserId().equals(userId)) {
            return ApiResponse.error("Bạn không có quyền hủy đơn hàng này");
        }
        if (!"PENDING".equals(order.getStatus())) {
            return ApiResponse.error("Chỉ có thể hủy đơn hàng ở trạng thái chờ xác nhận");
        }
        cancelOrderInternal(order, "Đơn hàng đã được hủy bởi khách hàng.");
        return ApiResponse.ok("Hủy đơn hàng thành công", null);
    }

    void cancelOrderInternal(Order order, String reason) {
        if (!"PENDING".equals(order.getStatus())) return;
        order.setStatus("CANCELLED");
        if ("BANK_TRANSFER".equals(order.getPaymentMethod())) {
            order.setPaymentStatus("EXPIRED");
        }
        orderRepository.save(order);
        List<OrderItem> items = orderItemRepository.findByOrderOrderId(order.getOrderId());
        for (OrderItem oi : items) {
            Product p = productRepository.findByIdWithPessimisticLock(oi.getProduct().getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", oi.getProduct().getProductId()));
            p.setStockQuantity(p.getStockQuantity() + oi.getQuantity());
            productRepository.save(p);
        }
        notificationService.create(order.getUser(),
                "Đơn hàng #" + order.getOrderId() + " đã bị hủy",
                reason,
                "ORDER",
                "orders.html");
    }

    public List<Long> findExpiredBankTransferOrderIds() {
        return orderRepository.findExpiredBankTransferOrderIds(
                LocalDateTime.now().minusHours(24));
    }

    public List<Long> findExpiredPendingOrderIds() {
        return orderRepository.findExpiredPendingOrderIds(
                LocalDateTime.now().minusHours(24));
    }

    @Transactional
    public void autoCancelExpiredOrder(Long orderId) {
        Order order = orderRepository.findByIdWithPessimisticLock(orderId).orElse(null);
        if (order == null) return;
        if (!"UNPAID".equals(order.getPaymentStatus())) return;
        if (!"PENDING".equals(order.getStatus())) return;
        if (!"BANK_TRANSFER".equals(order.getPaymentMethod())) return;
        if (order.getCustomerConfirmedAt() != null) return;
        if (order.getCreatedAt().plusHours(24).isAfter(LocalDateTime.now())) return;
        cancelOrderInternal(order,
                "Đơn hàng đã bị hủy vì chưa nhận được thanh toán trong 24 giờ. " +
                "Nếu bạn đã chuyển khoản, vui lòng liên hệ hỗ trợ.");
    }

    @Transactional
    public void autoCancelPendingOrder(Long orderId) {
        Order order = orderRepository.findByIdWithPessimisticLock(orderId).orElse(null);
        if (order == null) return;
        if (!"PENDING".equals(order.getStatus())) return;
        cancelOrderInternal(order,
                "Đơn hàng đã bị hủy tự động vì chờ xác nhận quá 24 giờ.");
    }

    @Transactional
    public ApiResponse<Void> restoreExpiredOrder(Long orderId, Long adminId) {
        Order order = orderRepository.findByIdWithPessimisticLock(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        if (!"CANCELLED".equals(order.getStatus())) {
            return ApiResponse.error("Chỉ khôi phục đơn đã hủy");
        }
        if (!"EXPIRED".equals(order.getPaymentStatus())) {
            return ApiResponse.error("Đơn không phải đã hết hạn thanh toán");
        }
        List<OrderItem> items = orderItemRepository.findByOrderOrderId(orderId);
        for (OrderItem oi : items) {
            Product p = productRepository.findByIdWithPessimisticLock(oi.getProduct().getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", oi.getProduct().getProductId()));
            if (p.getStockQuantity() < oi.getQuantity()) {
                return ApiResponse.error("Sản phẩm \"" + p.getName() +
                        "\" không đủ hàng (còn " + p.getStockQuantity() + ")");
            }
        }
        order.setStatus("CONFIRMED");
        order.setPaymentStatus("PAID");
        order.setConfirmedAt(LocalDateTime.now());
        orderRepository.save(order);
        for (OrderItem oi : items) {
            Product p = productRepository.findByIdWithPessimisticLock(oi.getProduct().getProductId())
                    .orElseThrow(() -> new ResourceNotFoundException("Product", oi.getProduct().getProductId()));
            p.setStockQuantity(p.getStockQuantity() - oi.getQuantity());
            productRepository.save(p);
        }
        notificationService.create(order.getUser(),
                "Đơn hàng #" + orderId + " đã được khôi phục",
                "Đơn hàng của bạn đã được xác nhận thanh toán và đang được chuẩn bị.",
                "ORDER",
                "orders.html");
        return ApiResponse.ok("Khôi phục đơn thành công", null);
    }

    @Transactional(readOnly = true)
    public List<Order> getAllBankTransferOrdersSorted() {
        return orderRepository.findAllBankTransferOrdersSorted();
    }

    private static final Map<String, List<String>> VALID_TRANSITIONS = Map.of(
        "PENDING", List.of("CONFIRMED", "CANCELLED"),
        "CONFIRMED", List.of("SHIPPING", "CANCELLED"),
        "SHIPPING", List.of("COMPLETED", "RETURNED"),
        "COMPLETED", List.of(),
        "CANCELLED", List.of(),
        "RETURNED", List.of()
    );

    @Transactional
    public ApiResponse<Void> updateOrderStatus(Long orderId, String statusCode) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        List<String> allowed = VALID_TRANSITIONS.getOrDefault(order.getStatus(), List.of());
        if (!allowed.contains(statusCode)) {
            return ApiResponse.error("Không thể chuyển từ trạng thái " + order.getStatus() + " sang " + statusCode);
        }
        order.setStatus(statusCode);
        if ("CONFIRMED".equals(statusCode) && "BANK_TRANSFER".equals(order.getPaymentMethod()) && "UNPAID".equals(order.getPaymentStatus())) {
            order.setPaymentStatus("PAID");
            order.setConfirmedAt(LocalDateTime.now());
        }
        orderRepository.save(order);
        String title;
        String message;
        switch (statusCode) {
            case "CONFIRMED" -> {
                title = "Đơn hàng #" + orderId + " đã xác nhận";
                message = "Đơn hàng của bạn đang được chuẩn bị.";
            }
            case "SHIPPING" -> {
                title = "Đơn hàng #" + orderId + " đang giao";
                message = "Đơn hàng của bạn đang trên đường giao đến bạn.";
            }
            case "COMPLETED" -> {
                title = "Đơn hàng #" + orderId + " hoàn thành";
                message = "Đơn hàng của bạn đã giao thành công. Cảm ơn bạn!";
            }
            case "CANCELLED" -> {
                title = "Đơn hàng #" + orderId + " đã bị hủy";
                message = "Đơn hàng của bạn đã bị hủy.";
                List<OrderItem> cancelItems = orderItemRepository.findByOrderOrderId(orderId);
                for (OrderItem oi : cancelItems) {
                    Product cp = productRepository.findByIdWithPessimisticLock(oi.getProduct().getProductId())
                            .orElse(null);
                    if (cp != null) {
                        cp.setStockQuantity(cp.getStockQuantity() + oi.getQuantity());
                        productRepository.save(cp);
                    }
                }
            }
            case "RETURNED" -> {
                title = "Đơn hàng #" + orderId + " đã bị trả lại";
                message = "Đơn hàng của bạn đã bị trả lại. Vui lòng liên hệ để được hỗ trợ.";
                List<OrderItem> returnItems = orderItemRepository.findByOrderOrderId(orderId);
                for (OrderItem oi : returnItems) {
                    Product rp = productRepository.findByIdWithPessimisticLock(oi.getProduct().getProductId())
                            .orElse(null);
                    if (rp != null) {
                        rp.setStockQuantity(rp.getStockQuantity() + oi.getQuantity());
                        productRepository.save(rp);
                    }
                }
            }
            default -> {
                title = "Đơn hàng #" + orderId + " cập nhật";
                message = "Trạng thái đơn hàng đã được cập nhật.";
            }
        }
        notificationService.create(order.getUser(), title, message,
                "ORDER",
                "orders.html");
        return ApiResponse.ok("Cập nhật trạng thái thành công", null);
    }

    @Transactional(readOnly = true)
    public List<Order> getAllOrders() {
        return orderRepository.findAll(Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"));
    }

    @Transactional(readOnly = true)
    public List<Order> getRecentOrders(int limit) {
        return orderRepository.findAll(PageRequest.of(0, limit, org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "createdAt"))).getContent();
    }

    public BigDecimal getRevenue(LocalDate from, LocalDate to) {
        LocalDateTime startDt = from.atStartOfDay();
        LocalDateTime endDt = to.atTime(23, 59, 59);
        Double rev = orderRepository.getRevenueByDateRange(startDt, endDt);
        return rev != null ? BigDecimal.valueOf(rev) : BigDecimal.ZERO;
    }

    public List<Map<String, Object>> getTopSellingProducts(int limit) {
        LocalDateTime startDt = LocalDate.of(2000, 1, 1).atStartOfDay();
        LocalDateTime endDt = LocalDate.now().atTime(23, 59, 59);

        List<Object[]> rows = orderItemRepository.getTopSellingProductsAll(startDt, endDt, PageRequest.of(0, limit));

        List<Map<String, Object>> result = new ArrayList<>();
        for (Object[] row : rows) {
            Map<String, Object> entry = new LinkedHashMap<>();
            entry.put("productId", row[0]);
            entry.put("productName", row[1]);
            entry.put("totalQuantity", ((Number) row[2]).intValue());
            entry.put("totalRevenue", row[3]);
            result.add(entry);
        }
        return result;
    }

    @Transactional(readOnly = true)
    public boolean hasUserPurchasedProduct(Long userId, Long productId) {
        List<Order> orders = orderRepository.findByUserUserIdOrderByCreatedAtDesc(userId);
        for (Order order : orders) {
            if ("COMPLETED".equals(order.getStatus())) {
                for (OrderItem item : order.getOrderItems()) {
                    if (item.getProduct() != null && item.getProduct().getProductId().equals(productId)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    public Map<String, Long> getOrderCountByStatus() {
        Map<String, Long> counts = new LinkedHashMap<>();
        String[] statuses = {"PENDING", "CONFIRMED", "SHIPPING", "COMPLETED", "RETURNED", "CANCELLED"};
        for (String status : statuses) {
            counts.put(status, orderRepository.countByStatus(status));
        }
        return counts;
    }
}
