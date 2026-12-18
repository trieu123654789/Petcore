package com.petcore.dto.response;

import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
public class PaymentInfoResponse {
    private Long orderId;
    private String orderCode;
    private String bankName;
    private String accountNumber;
    private String accountHolder;
    private BigDecimal amount;
    private String qrUrl;
    private String paymentStatus;
    private LocalDateTime createdAt;
    private int timeoutMinutes;
    private LocalDateTime customerConfirmedAt;
}
