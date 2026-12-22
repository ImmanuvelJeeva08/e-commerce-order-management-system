package com.example.e_commerce_order_management_system.responseDTO;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record DashboardWidgetQueryResult(
        List<String> columns,
        List<Map<String, Object>> rows,
        int rowCount,
        boolean truncated,
        LocalDateTime executedAt
) { }
