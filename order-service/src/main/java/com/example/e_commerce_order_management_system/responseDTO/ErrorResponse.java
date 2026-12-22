package com.example.e_commerce_order_management_system.responseDTO;

import java.time.LocalDateTime;

public record ErrorResponse(
        int status,
        String message,
        String path,
        LocalDateTime localDateTime
){}
