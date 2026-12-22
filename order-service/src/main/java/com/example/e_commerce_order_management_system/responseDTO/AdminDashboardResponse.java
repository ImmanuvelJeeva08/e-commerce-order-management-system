package com.example.e_commerce_order_management_system.responseDTO;

import java.math.BigDecimal;
import java.util.Map;

public record AdminDashboardResponse(
        long totalOrders,
        long pendingOrders,
        long totalProducts,
        BigDecimal paidRevenue,
        long lowStockProducts,
        Map<String, Long> ordersByStatus
) { }
