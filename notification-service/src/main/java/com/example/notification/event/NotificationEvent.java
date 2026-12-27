package com.example.notification.event;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
public record NotificationEvent(
        String eventId,
        String eventType,
        LocalDateTime occurredAt,
        String customerId,
        String customerName,
        String email,
        String mobileNumber,
        String orderId,
        String orderStatus,
        BigDecimal totalAmount,
        String currency,
        Map<String, String> details) { }
