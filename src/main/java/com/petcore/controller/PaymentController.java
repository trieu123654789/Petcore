package com.petcore.controller;

import com.petcore.dto.response.ApiResponse;
import com.petcore.dto.response.PaymentInfoResponse;
import com.petcore.dto.response.PaymentStatusResponse;
import com.petcore.service.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/orders/{orderId}/payment")
@RequiredArgsConstructor
public class PaymentController {

    private final PaymentService paymentService;

    private Long getCurrentUserId() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        return auth != null ? (Long) auth.getDetails() : null;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PaymentInfoResponse>> getPaymentInfo(
            @PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.ok(
                paymentService.getPaymentInfo(orderId, getCurrentUserId())));
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<PaymentStatusResponse>> getPaymentStatus(
            @PathVariable Long orderId) {
        return ResponseEntity.ok(ApiResponse.ok(
                paymentService.getPaymentStatus(orderId, getCurrentUserId())));
    }

    @PutMapping("/mark-transferred")
    public ResponseEntity<ApiResponse<Void>> markTransferred(
            @PathVariable Long orderId) {
        return ResponseEntity.ok(
                paymentService.markTransferred(orderId, getCurrentUserId()));
    }
}
