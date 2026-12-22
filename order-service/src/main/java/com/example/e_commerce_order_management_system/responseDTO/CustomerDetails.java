package com.example.e_commerce_order_management_system.responseDTO;

import java.util.List;

public record CustomerDetails (
        UserResponse userDetails,
        List<OrderResponse> orderDetails,
        List<AddressResponse> addressDetails
){
}
