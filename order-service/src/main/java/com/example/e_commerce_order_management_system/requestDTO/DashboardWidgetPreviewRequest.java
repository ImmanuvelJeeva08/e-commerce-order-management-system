package com.example.e_commerce_order_management_system.requestDTO;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record DashboardWidgetPreviewRequest(
        @NotBlank(message = "SQL query is required")
        @Size(max = 4000, message = "SQL query must be 4000 characters or fewer")
        String querySql
) { }
