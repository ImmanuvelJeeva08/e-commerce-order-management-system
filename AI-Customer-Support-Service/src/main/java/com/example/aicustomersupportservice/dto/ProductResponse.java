package com.example.aicustomersupportservice.dto;

import java.math.BigDecimal;

public record ProductResponse(
        String uuid,
        String name,
        BigDecimal price,
        BigDecimal stockAvailable
) { }
