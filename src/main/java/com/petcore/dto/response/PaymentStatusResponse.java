package com.petcore.dto.response;

import lombok.Data;

@Data
public class PaymentStatusResponse {
    private String paymentStatus;
    private String orderStatus;
    private String orderCode;
}
