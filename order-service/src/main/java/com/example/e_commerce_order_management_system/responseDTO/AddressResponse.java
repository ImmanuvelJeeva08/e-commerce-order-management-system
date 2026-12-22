package com.example.e_commerce_order_management_system.responseDTO;

import com.example.e_commerce_order_management_system.utils.FieldValidation;
import jakarta.validation.constraints.NotBlank;

public record AddressResponse (
        String addressLine1,

        String addressLine2,

        String city,

        String state,

        String country,

        String postalCode
) { }
