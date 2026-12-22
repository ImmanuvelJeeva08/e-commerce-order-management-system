package com.example.aicustomersupportservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Mirrors the Order Service response. Customer identifiers are deliberately not used in prompts. */
public record OrderResponse(
        String orderId,
        String customerId,
        String orderStatus,
        List<OrderItemResponse> items,
        BigDecimal totalAmount,
        String currency,
        LocalDateTime dateCreated
) {
    public record OrderItemResponse(
            String productId,
            String productName,
            Integer quantity,
            BigDecimal price,
            BigDecimal totalPrice
    ) { }
}
