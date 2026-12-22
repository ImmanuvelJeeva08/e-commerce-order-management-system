package com.example.payment.dto;

import com.example.payment.domain.PaymentStatus;

public record PaymentLinkResponse(
        String paymentId,
        String orderId,
        String providerLinkId,
        String paymentUrl,
        long amountPaise,
        String currency,
        PaymentStatus status)
{ }
