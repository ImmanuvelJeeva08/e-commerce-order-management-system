package com.example.aicustomersupportservice.dto;

import java.math.BigDecimal;

public record PaymentStatusForAssistant(
        String status,
        BigDecimal amount,
        String currency
) { }
