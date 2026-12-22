package com.example.e_commerce_order_management_system.responseDTO;

import com.example.e_commerce_order_management_system.enums.DashboardWidgetChartType;

import java.time.LocalDateTime;

public record DashboardWidgetResponse(
        String uuid,
        String title,
        String description,
        String querySql,
        DashboardWidgetChartType chartType,
        Integer gridColumns,
        Integer displayOrder,
        boolean active,
        LocalDateTime createdAt,
        LocalDateTime updatedAt
) { }
