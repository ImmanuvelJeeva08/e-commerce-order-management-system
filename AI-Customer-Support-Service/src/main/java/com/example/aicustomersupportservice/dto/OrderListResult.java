package com.example.aicustomersupportservice.dto;

import java.util.List;

public record OrderListResult(
        List<OrderListItem> orders,
        int totalOrders,
        int offset,
        boolean moreAvailable
) { }
