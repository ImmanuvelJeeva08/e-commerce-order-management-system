package com.example.e_commerce_order_management_system.config;

import com.example.e_commerce_order_management_system.responseDTO.PaymentLinkResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

@Component
@RequiredArgsConstructor
public class PaymentServiceClient {

    private final RestClient paymentRestClient;

    public PaymentLinkResponse createPaymentLink(String orderId) {

        Authentication authentication =
                SecurityContextHolder.getContext().getAuthentication();

        if (!(authentication instanceof JwtAuthenticationToken jwtAuthentication)) {
            throw new IllegalStateException(
                    "Authenticated JWT is not available for Payment Service call"
            );
        }

        String jwt = jwtAuthentication.getToken().getTokenValue();

        return paymentRestClient.post()
                .uri("/api/payments/orders/{orderId}/link", orderId)
                .headers(headers ->
                        headers.setBearerAuth(jwt)
                )
                .retrieve()
                .body(PaymentLinkResponse.class);
    }
}
