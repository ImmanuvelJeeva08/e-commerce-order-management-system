package com.example.e_commerce_order_management_system.responseDTO;

public record CurrentUserResponse(
        String uuid,
        String name,
        String email,
        String mobileNumber,
        String role
) { }
