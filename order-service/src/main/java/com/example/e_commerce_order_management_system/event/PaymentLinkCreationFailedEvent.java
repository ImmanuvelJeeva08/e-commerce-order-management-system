package com.example.e_commerce_order_management_system.event;

import java.time.LocalDateTime;

public record PaymentLinkCreationFailedEvent(
        String eventId,
        String paymentId,
        String orderId,
        String reason,
        LocalDateTime failedAt
) {
}
