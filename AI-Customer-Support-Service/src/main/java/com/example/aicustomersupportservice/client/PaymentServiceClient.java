package com.example.aicustomersupportservice.client;

import com.example.aicustomersupportservice.dto.PaymentStatusForAssistant;
//import com.example.aicustomersupportservice.dto.PaymentStatusResponse;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.client.RestClient;

import java.math.BigDecimal;

@Component
public class PaymentServiceClient {
    private final RestClient paymentRestClient;

    public PaymentServiceClient(@Qualifier("paymentRestClient") RestClient paymentRestClient) {
        this.paymentRestClient = paymentRestClient;
    }

    public PaymentStatusForAssistant getPaymentStatus(String orderId, String accessToken) {
        PaymentStatusResponse response = paymentRestClient.get()
                .uri("/api/payments/orders/{orderId}", orderId)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .retrieve()
                .body(PaymentStatusResponse.class);

        if (response == null) {
            throw new IllegalStateException("Payment details are unavailable.");
        }
        return new PaymentStatusForAssistant(
                response.status().name(),
                BigDecimal.valueOf(response.amountPaise(), 2),
                response.currency()
        );
    }

    public record PaymentStatusResponse(
            String paymentId,
            String orderId,
            String providerPaymentId,
            PaymentStatus status,
            long amountPaise,
            String currency
    ) { }

    public enum PaymentStatus {
        CREATING, PAYMENT_PENDING, LINK_CREATION_FAILED, PAID, EXPIRED, CANCELLED, NEEDS_RECONCILIATION
    }
}
