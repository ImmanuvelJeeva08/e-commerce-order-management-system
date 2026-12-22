package com.example.e_commerce_order_management_system.requestDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

public record OrderRequest (
        @NotBlank
        String customerId,

        @NotEmpty
        List<OrderItemRequest> items
) { }
