package com.example.aicustomersupportservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderDetailsForAssistant(
        String orderStatus,
        BigDecimal totalAmount,
        String currency,
        LocalDateTime dateCreated,
        List<Item> items
) {
    public record Item(String productName, int quantity, BigDecimal unitPrice, BigDecimal totalPrice) { }
}
