package com.example.payment.dto;

import com.example.payment.domain.PaymentStatus;

public record PaymentStatusResponse(
        String paymentId,
        String orderId,
        String providerPaymentId,
        PaymentStatus status,
        long amountPaise,
        String currency)
{ }
