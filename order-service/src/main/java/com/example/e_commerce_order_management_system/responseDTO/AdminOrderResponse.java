package com.example.e_commerce_order_management_system.responseDTO;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public record AdminOrderResponse(
        String orderId,
        String customerId,
        String customerName,
        String customerEmail,
        String orderStatus,
        List<OrderItemResponse> items,
        BigDecimal totalAmount,
        LocalDateTime dateCreated
) { }
