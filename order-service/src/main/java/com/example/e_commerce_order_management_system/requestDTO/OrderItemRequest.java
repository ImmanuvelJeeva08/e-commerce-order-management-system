package com.example.e_commerce_order_management_system.requestDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

public record OrderItemRequest(
        @NotBlank
        String productId,

        @NotNull
        @Positive
        Integer quantity
) { }
