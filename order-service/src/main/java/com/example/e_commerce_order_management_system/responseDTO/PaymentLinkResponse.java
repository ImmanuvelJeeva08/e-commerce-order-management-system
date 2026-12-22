package com.example.e_commerce_order_management_system.responseDTO;

import com.example.e_commerce_order_management_system.enums.PaymentStatus;

public record PaymentLinkResponse(
        String paymentId,
        String orderId,
        String providerLinkId,
        String paymentUrl,
        long amountPaise,
        String currency,
        PaymentStatus status
) {
}
