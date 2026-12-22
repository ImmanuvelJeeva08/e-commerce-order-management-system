package com.example.e_commerce_order_management_system.event;

import java.time.LocalDateTime;

public record PaymentLinkClosedEvent(
        String eventId,
        String paymentId,
        String orderId,
        String providerStatus,
        LocalDateTime closedAt
) {
}
