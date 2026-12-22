package com.example.e_commerce_order_management_system.responseDTO;

import java.math.BigDecimal;

public record OrderItemResponse (
        String productId,
        String productName,
        Integer quantity,
        BigDecimal price,
        BigDecimal totalPrice
) { }
