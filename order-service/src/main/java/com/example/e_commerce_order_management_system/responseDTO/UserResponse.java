package com.example.e_commerce_order_management_system.responseDTO;

import com.example.e_commerce_order_management_system.requestDTO.AddressRequest;

import java.util.List;

public record UserResponse(
        String uuid,
        String name,
        String email,
        String mobileNumber
) { }
