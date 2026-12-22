package com.example.aicustomersupportservice.dto;

import java.math.BigDecimal;

public record ProductForAssistant(String name, BigDecimal price, BigDecimal stockAvailable) { }
