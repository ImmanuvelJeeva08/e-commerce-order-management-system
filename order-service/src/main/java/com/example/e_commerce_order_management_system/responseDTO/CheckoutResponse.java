package com.example.e_commerce_order_management_system.responseDTO;

public record CheckoutResponse(
        OrderResponse order,
        PaymentLinkResponse payment
) {
}
