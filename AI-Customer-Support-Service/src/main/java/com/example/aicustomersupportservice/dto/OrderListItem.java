package com.example.aicustomersupportservice.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record OrderListItem(
        int serialNumber,
        String orderStatus,
        BigDecimal totalAmount,
        String currency,
        LocalDateTime dateCreated
) { }
