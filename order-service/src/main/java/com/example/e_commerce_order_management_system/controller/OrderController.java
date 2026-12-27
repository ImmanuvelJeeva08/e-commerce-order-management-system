package com.example.e_commerce_order_management_system.controller;

import com.example.e_commerce_order_management_system.config.PaymentServiceClient;
import com.example.e_commerce_order_management_system.event.OrderShippedEvent;
import com.example.e_commerce_order_management_system.requestDTO.OrderRequest;
import com.example.e_commerce_order_management_system.requestDTO.UserRequest;
import com.example.e_commerce_order_management_system.responseDTO.*;
import com.example.e_commerce_order_management_system.service.OrderService;
import com.example.e_commerce_order_management_system.repository.UserRepository;
import com.example.e_commerce_order_management_system.entity.User;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.AccessDeniedException;
import com.example.e_commerce_order_management_system.utils.CopyFields;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

@RestController
@RequestMapping("/api/orders/")
@RequiredArgsConstructor
public class OrderController {

    private final OrderService orderService;
    private final PaymentServiceClient paymentServiceClient;
    private final UserRepository userRepository;


    @PostMapping("/place")
    public ResponseEntity<APIResponse<CheckoutResponse>> placeOrder(
            @RequestBody OrderRequest orderRequest,
            @RequestHeader("Idempotency-Key") String idempotencyKey,
            Authentication authentication) {

        // The customerId in the body must be the signed-in customer: nobody can place orders for someone else.
        User caller = userRepository.findByEmail(authentication.getName()).orElseThrow();
        if (!caller.getUuid().equals(orderRequest.customerId())) {
            throw new AccessDeniedException("You cannot place an order for another customer");
        }

        OrderResponse order = orderService.createOrder(orderRequest, idempotencyKey);
        PaymentLinkResponse payment = paymentServiceClient.createPaymentLink(order.orderId());
        orderService.publishOrderPlacedEvent(
                order.orderId(),
                payment.paymentUrl()
        );
        CheckoutResponse checkout = new CheckoutResponse(order, payment);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new APIResponse<>(
                        "Order and payment link created successfully",
                        checkout
                ));
    }

    /**
     * Opens (or re-opens) the payment page of an order that is still waiting for payment. Lets the browser
     * talk only to this service, which forwards the caller's JWT to the Payment Service.
     */
    @PostMapping("/pay/{orderId}")
    public ResponseEntity<APIResponse<PaymentLinkResponse>> payOrder(@PathVariable String orderId, Authentication authentication) {
        OrderResponse order = orderService.getOrderByOrderId(orderId);
        User user = userRepository.findByEmail(authentication.getName()).orElseThrow();
        if (!user.getUuid().equals(order.customerId())) throw new AccessDeniedException("You cannot pay for another customer's order");
        if (!"PENDING_PAYMENT".equals(order.orderStatus())) {
            throw new IllegalStateException("Only orders that are waiting for payment can be paid");
        }
        PaymentLinkResponse payment = paymentServiceClient.createPaymentLink(orderId);
        return ResponseEntity.ok(new APIResponse<>("Payment link ready", payment));
    }

    @GetMapping("/my")
    public ResponseEntity<APIResponse<List<OrderResponse>>> getMyOrders(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user was not found"));
        return orderService.getAllCustomerOrders(user.getUuid());
    }

    @GetMapping("/get/{uuid}")
    public ResponseEntity<APIResponse<OrderResponse>> getOrder(
            @PathVariable String uuid,
            Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user was not found"));

        // Ownership is enforced in the database query; an order belonging to
        // another customer is indistinguishable from a missing order.
        OrderResponse orderResponse =
                orderService.getOrderByOrderIdAndCustomerId(uuid, user.getUuid());

        return ResponseEntity.ok(
                new APIResponse<>("Order Successfully Found", orderResponse));
    }

    @GetMapping("/getAll/{uuid}")
    public ResponseEntity<APIResponse<List<OrderResponse>>> getAllCustomerOrders(@PathVariable String uuid, Authentication authentication){
        User user = userRepository.findByEmail(authentication.getName()).orElseThrow();
        if (!user.getUuid().equals(uuid)) throw new AccessDeniedException("You cannot access another customer's orders");
        return orderService.getAllCustomerOrders(uuid);
    }

    @PostMapping("/cancel/{orderId}")
    public ResponseEntity<APIResponse<OrderResponse>> placeOrder(@PathVariable String orderId, Authentication authentication){
        OrderResponse existing = orderService.getOrderByOrderId(orderId);
        User user = userRepository.findByEmail(authentication.getName()).orElseThrow();
        if (!user.getUuid().equals(existing.customerId())) throw new AccessDeniedException("You cannot cancel another customer's order");
        OrderResponse orderResponse = orderService.cancelOrder(orderId);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new APIResponse<>("Order Successfully Cancelled", orderResponse));
    }
}
