package com.example.e_commerce_order_management_system.requestDTO;

import com.example.e_commerce_order_management_system.entity.Order;
import com.example.e_commerce_order_management_system.utils.FieldValidation;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.List;

public record UserRequest(

        String uuid,

        @NotBlank(message = FieldValidation.NAME)
        String name,

        @Email(message = FieldValidation.EMAIL_INVALID)
        @NotBlank(message = FieldValidation.EMAIL)
        String email,

        @NotBlank(message = FieldValidation.MOBILE_NUMBER)
        String mobileNumber,

        @NotBlank(message = FieldValidation.PASSWORD)
        String password,

        List<AddressRequest> addresses

) { }
