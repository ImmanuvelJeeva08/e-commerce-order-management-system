package com.example.e_commerce_order_management_system.event;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

public record OrderCreatedEvent(
    String orderId,
    String customerId,
    String eventId,
    LocalDateTime createdAt
) { }
