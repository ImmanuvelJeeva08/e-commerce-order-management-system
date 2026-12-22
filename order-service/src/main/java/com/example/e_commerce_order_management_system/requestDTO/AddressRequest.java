package com.example.e_commerce_order_management_system.requestDTO;

import com.example.e_commerce_order_management_system.utils.FieldValidation;
import jakarta.validation.constraints.NotBlank;

public record AddressRequest(

        String uuid,

        @NotBlank(message = FieldValidation.ADDRESS_LINE)
        String addressLine1,

        String addressLine2,

        @NotBlank(message = FieldValidation.CITY)
        String city,

        @NotBlank(message = FieldValidation.STATE)
        String state,

        @NotBlank(message = FieldValidation.COUNTRY)
        String country,

        @NotBlank(message = FieldValidation.POSTALCODE)
        String postalCode
) { }
