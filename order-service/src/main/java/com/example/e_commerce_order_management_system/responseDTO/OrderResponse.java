package com.example.e_commerce_order_management_system.responseDTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record OrderResponse(
        String orderId,
        String customerId,
        String orderStatus,
        List<OrderItemResponse> items,
        BigDecimal totalAmount,
        String currency,
        LocalDateTime dateCreated
) { }
