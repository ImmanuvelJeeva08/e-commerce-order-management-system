package com.example.payment.client;

import com.example.payment.config.PaymentProperties;
import com.example.payment.dto.APIResponse;
import com.example.payment.dto.OrderPaymentSummary;
import com.example.payment.exception.PaymentGatewayException;
import com.example.payment.exception.PaymentValidationException;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

@Component
public class OrderServiceClient {
    private final RestClient client;
    private final PaymentProperties properties;

    public OrderServiceClient(@Qualifier("orderRestClient") RestClient client,
                              PaymentProperties properties) {
        this.client = client;
        this.properties = properties;
    }


    /** Verifies that the authenticated caller owns the order before exposing payment data. */
    public void verifyOwnership(String orderId, String accessToken) {
        try {
            APIResponse<OrderPaymentSummary> result = client.get()
                    .uri("/api/orders/get/{orderId}", orderId)
                    .headers(headers -> headers.setBearerAuth(accessToken))
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            if (result == null || result.getData() == null
                    || !orderId.equals(result.getData().orderId())) {
                throw new PaymentValidationException("Order not found");
            }
        } catch (RestClientException ex) {
            throw new PaymentValidationException("Order not found or not accessible");
        }
    }

    public OrderPaymentSummary fetch(String orderId, String accessToken) {
        try {
            APIResponse<OrderPaymentSummary> result = client.get()
                    .uri("/api/orders/get/{orderId}", orderId)
                    .headers(headers -> {
                        headers.add(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken);
                    })
                    .retrieve()
                    .body(new ParameterizedTypeReference<>() {});
            if (result == null || result.getData() == null
                    || result.getData().orderId() == null
                    || !orderId.equals(result.getData().orderId())
                    || result.getData().totalAmount() == null || result.getData().totalAmount().signum() <= 0
                    || !"INR".equals(result.getData().currency())
                    || !"PENDING_PAYMENT".equals(result.getData().orderStatus())
            ) {
                throw new PaymentValidationException("Order must exist, be PENDING_PAYMENT and have a positive INR amount");}
            return result.getData();
        } catch (RestClientException ex) {
            throw new PaymentGatewayException("Cannot retrieve verified order data from Order Service", ex);
        }
    }
}
