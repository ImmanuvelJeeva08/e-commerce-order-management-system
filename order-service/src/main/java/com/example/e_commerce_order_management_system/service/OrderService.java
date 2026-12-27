package com.example.e_commerce_order_management_system.service;

import com.example.e_commerce_order_management_system.requestDTO.OrderRequest;
import com.example.e_commerce_order_management_system.responseDTO.APIResponse;
import com.example.e_commerce_order_management_system.responseDTO.OrderResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface OrderService {
    OrderResponse createOrder(OrderRequest orderRequest, String idempotencyKey);

    OrderResponse getOrderByOrderId(String orderId);

    OrderResponse getOrderByOrderIdAndCustomerId(String orderId, String customerId);

    public ResponseEntity<APIResponse<List<OrderResponse>>> getAllCustomerOrders(String customerId);

    OrderResponse cancelOrder(String orderId);

    void publishOrderPlacedEvent(String orderId, String paymentUrl);

}
