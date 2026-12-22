package com.example.e_commerce_order_management_system.event;

import java.time.Instant;
import java.time.LocalDateTime;

public record PaymentSucceededEvent(
        String eventId,
        String orderId,
        String paymentId,
        String providerPaymentId,
        long amountPaise,
        String currency,
        LocalDateTime paidAt
) {
}
