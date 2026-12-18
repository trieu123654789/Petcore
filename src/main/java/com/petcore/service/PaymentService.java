package com.petcore.service;

import com.petcore.dto.response.PaymentInfoResponse;
import com.petcore.dto.response.PaymentStatusResponse;
import com.petcore.dto.response.ApiResponse;
import com.petcore.entity.Order;
import com.petcore.entity.OrderItem;
import com.petcore.entity.Product;
import com.petcore.exception.ResourceNotFoundException;
import com.petcore.repository.OrderItemRepository;
import com.petcore.repository.OrderRepository;
import com.petcore.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class PaymentService {

    private final OrderRepository orderRepository;
    private final OrderItemRepository orderItemRepository;
    private final ProductRepository productRepository;
    private final NotificationService notificationService;

    @Value("${app.payment.bank-name}")
    private String bankName;
    @Value("${app.payment.bank-bin}")
    private String bankBin;
    @Value("${app.payment.account-number}")
    private String accountNumber;
    @Value("${app.payment.account-holder}")
    private String accountHolder;
    @Value("${app.payment.unpaid-timeout-minutes}")
    private int timeoutMinutes;

    @Transactional(readOnly = true)
    public PaymentInfoResponse getPaymentInfo(Long orderId, Long userId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        if (!order.getUser().getUserId().equals(userId)) {
            throw new AccessDeniedException("Không có quyền truy cập");
        }
        if (!"BANK_TRANSFER".equals(order.getPaymentMethod())) {
            throw new IllegalArgumentException("Đơn hàng không phải chuyển khoản ngân hàng");
        }
        String qrUrl = String.format(
                "https://img.vietqr.io/image/%s-%s-compact2.png?amount=%s&addInfo=%s&accountName=%s",
                bankBin, accountNumber,
                order.getTotalAmount().toPlainString(),
                URLEncoder.encode(order.getOrderCode(), StandardCharsets.UTF_8),
                URLEncoder.encode(accountHolder, StandardCharsets.UTF_8)
        );
        PaymentInfoResponse resp = new PaymentInfoResponse();
        resp.setOrderId(order.getOrderId());
        resp.setOrderCode(order.getOrderCode());
        resp.setBankName(bankName);
        resp.setAccountNumber(accountNumber);
        resp.setAccountHolder(accountHolder);
        resp.setAmount(order.getTotalAmount());
        resp.setQrUrl(qrUrl);
        resp.setPaymentStatus(order.getPaymentStatus());
        resp.setCreatedAt(order.getCreatedAt());
        resp.setTimeoutMinutes(timeoutMinutes);
        resp.setCustomerConfirmedAt(order.getCustomerConfirmedAt());
        return resp;
    }

    @Transactional(readOnly = true)
    public PaymentStatusResponse getPaymentStatus(Long orderId, Long userId) {
        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        if (!order.getUser().getUserId().equals(userId)) {
            throw new AccessDeniedException("Không có quyền truy cập");
        }
        PaymentStatusResponse resp = new PaymentStatusResponse();
        resp.setPaymentStatus(order.getPaymentStatus());
        resp.setOrderStatus(order.getStatus());
        resp.setOrderCode(order.getOrderCode());
        return resp;
    }

    @Transactional
    public ApiResponse<Void> markTransferred(Long orderId, Long userId) {
        Order order = orderRepository.findByIdWithPessimisticLock(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        if (!order.getUser().getUserId().equals(userId)) {
            return ApiResponse.error("Không có quyền");
        }
        if (!"BANK_TRANSFER".equals(order.getPaymentMethod())) {
            return ApiResponse.error("Đơn hàng không phải chuyển khoản ngân hàng");
        }
        if (!"UNPAID".equals(order.getPaymentStatus())) {
            return ApiResponse.error("Đơn hàng đã được xác nhận hoặc đã hết hạn");
        }
        if (order.getCustomerConfirmedAt() != null) {
            return ApiResponse.ok("Đã ghi nhận trước đó", null);
        }
        order.setCustomerConfirmedAt(LocalDateTime.now());
        orderRepository.save(order);
        log.info("Order {} marked as transferred by customer {}", orderId, userId);
        return ApiResponse.ok("Đã ghi nhận — đang chờ shop xác nhận", null);
    }

    @Transactional
    public ApiResponse<Void> confirmPayment(Long orderId, Long adminId) {
        Order order = orderRepository.findByIdWithPessimisticLock(orderId)
                .orElseThrow(() -> new ResourceNotFoundException("Order", orderId));
        if ("PAID".equals(order.getPaymentStatus())) {
            return ApiResponse.ok("Đã xác nhận trước đó", null);
        }
        if ("UNPAID".equals(order.getPaymentStatus())) {
            order.setPaymentStatus("PAID");
            if ("PENDING".equals(order.getStatus())) {
                order.setStatus("CONFIRMED");
            }
            order.setConfirmedAt(LocalDateTime.now());
            orderRepository.save(order);
            log.info("Order {} payment confirmed by admin {}", orderId, adminId);
            notificationService.create(order.getUser(),
                    "Đơn hàng #" + orderId + " đã xác nhận thanh toán",
                    "Chúng tôi đã nhận được thanh toán. Đơn hàng đang được chuẩn bị.",
                    "ORDER",
                    "orders.html");
            return ApiResponse.ok("Xác nhận thành công", null);
        }
        if ("EXPIRED".equals(order.getPaymentStatus()) && "CANCELLED".equals(order.getStatus())) {
            List<OrderItem> items = orderItemRepository.findByOrderOrderId(orderId);
            for (OrderItem oi : items) {
                Product p = oi.getProduct();
                if (p.getStockQuantity() < oi.getQuantity()) {
                    return ApiResponse.error("Sản phẩm \"" + p.getName() +
                            "\" không đủ hàng (còn " + p.getStockQuantity() + ") — không thể khôi phục");
                }
            }
            order.setStatus("CONFIRMED");
            order.setPaymentStatus("PAID");
            order.setConfirmedAt(LocalDateTime.now());
            orderRepository.save(order);
            for (OrderItem oi : items) {
                Product p = oi.getProduct();
                p.setStockQuantity(p.getStockQuantity() - oi.getQuantity());
                productRepository.save(p);
            }
            log.info("Order {} payment confirmed (auto-restored from EXPIRED) by admin {}", orderId, adminId);
            notificationService.create(order.getUser(),
                    "Đơn hàng #" + orderId + " đã được khôi phục và xác nhận thanh toán",
                    "Đơn hàng của bạn đã được xác nhận và đang được chuẩn bị.",
                    "ORDER",
                    "orders.html");
            return ApiResponse.ok("Đã khôi phục và xác nhận thanh toán", null);
        }
        return ApiResponse.error("Trạng thái thanh toán không hợp lệ");
    }
}
