package com.example.e_commerce_order_management_system.requestDTO;

import com.example.e_commerce_order_management_system.utils.FieldValidation;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductRequest (

    String uuid,

    @NotBlank(message = FieldValidation.NAME)
    String name,

    @NotNull(message = FieldValidation.PRICE)
    @Positive(message = "Price must be positive")
    BigDecimal price,

    @NotNull(message = FieldValidation.STOCK_AVAILABLE)
    @PositiveOrZero(message = "Stock cannot be negative")
    BigDecimal stockAvailable,

    LocalDateTime dateCreated,
    LocalDateTime dateModified
) {}
