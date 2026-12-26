package com.example.payment.controller;

import com.example.payment.dto.PaymentLinkResponse;
import com.example.payment.dto.PaymentStatusResponse;
import com.example.payment.service.PaymentService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.*;

@RestController
public class PaymentController {
    private final PaymentService payments;

    public PaymentController(PaymentService payments ) {
        this.payments = payments;
    }

    @PostMapping("/api/payments/orders/{orderId}/link")
    public ResponseEntity<PaymentLinkResponse> createLink(@PathVariable String orderId, JwtAuthenticationToken authentication) {
        String accessToken = authentication.getToken().getTokenValue();
        return ResponseEntity.ok(payments.createOrGetLink(orderId, accessToken));
    }

    @GetMapping("/api/payments/orders/{orderId}")
    public ResponseEntity<PaymentStatusResponse> status(@PathVariable String orderId, JwtAuthenticationToken authentication) {
        System.out.println("Check payment status = "+orderId);
        return ResponseEntity.ok(payments.getStatus(
                orderId, authentication.getToken().getTokenValue()));
    }

    /** Restrict routing to trusted internal clients, not the public Gateway. */
    @PostMapping("/internal/payments/orders/{orderId}/reconcile")
    public ResponseEntity<PaymentStatusResponse> reconcile(
            @PathVariable String orderId,
            @RequestHeader(value = "X-Internal-Service-Token", required = false) String token) {
        return ResponseEntity.ok(payments.reconcile(orderId));
    }
}
