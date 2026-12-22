package com.example.e_commerce_order_management_system.requestDTO;

import com.example.e_commerce_order_management_system.enums.DashboardWidgetChartType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record DashboardWidgetRequest(
        @NotBlank(message = "Widget title is required")
        @Size(max = 80, message = "Widget title must be 80 characters or fewer")
        String title,

        @Size(max = 240, message = "Description must be 240 characters or fewer")
        String description,

        @NotBlank(message = "SQL query is required")
        @Size(max = 4000, message = "SQL query must be 4000 characters or fewer")
        String querySql,

        @NotNull(message = "Chart type is required")
        DashboardWidgetChartType chartType,

        @NotNull @Min(1) @Max(2)
        Integer gridColumns,

        @NotNull @Min(0) @Max(1000)
        Integer displayOrder,

        Boolean active
) { }
