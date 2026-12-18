package com.petcore.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OrderRequest {
    @NotBlank
    private String shippingAddress;

    @NotNull
    private String paymentMethodCode;

    private Long shippingPartnerId;

    private String couponCode;
}
