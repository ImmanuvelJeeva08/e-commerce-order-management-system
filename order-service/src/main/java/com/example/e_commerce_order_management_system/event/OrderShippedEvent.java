package com.example.e_commerce_order_management_system.event;

import java.time.Instant;
import java.time.LocalDateTime;

public record OrderShippedEvent (
        String orderId,
        String customerId,
        String eventId,
        String orderShipmentId,
        LocalDateTime createdAt
)
{ }
