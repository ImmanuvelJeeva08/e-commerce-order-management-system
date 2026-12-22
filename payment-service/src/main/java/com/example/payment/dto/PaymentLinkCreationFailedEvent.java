package com.example.payment.dto;

import java.time.LocalDateTime;

public record PaymentLinkCreationFailedEvent(
        String eventId,
        String paymentId,
        String orderId,
        String reason,
        LocalDateTime failedAt
) {
}
