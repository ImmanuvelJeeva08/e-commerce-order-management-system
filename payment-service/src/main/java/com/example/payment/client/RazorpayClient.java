package com.example.payment.client;

import com.example.payment.config.PaymentProperties;
import com.example.payment.dto.RazorpayPaymentLink;
import com.example.payment.exception.ConfirmedRazorpayRejectionException;
import com.example.payment.exception.PaymentBadRequestException;
import com.example.payment.exception.PaymentGatewayException;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Optional;

@Component
public class RazorpayClient {
    private final RestClient client;
    private final PaymentProperties properties;

    public RazorpayClient(@Qualifier("razorpayRestClient") RestClient client,
                          PaymentProperties properties) {
        this.client = client;
        this.properties = properties;
    }

    public RazorpayLink createPaymentLink(
            String paymentId,
            String orderId,
            long amountPaise) {

        String callbackUrl = UriComponentsBuilder
                .fromUriString(properties.razorpay().callbackUrl())
                .queryParam("orderId", "{orderId}")
                .encode()
                .buildAndExpand(orderId)
                .toUriString();

        try {
            RazorpayLink created = client.post()
                    .uri("/payment_links")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of(
                            "amount", amountPaise,
                            "currency", "INR",
                            "accept_partial", false,
                            "reference_id", paymentId,
                            "description", "Payment for Order " + orderId,
                            "callback_url", callbackUrl,
                            "callback_method", "get"
                    ))
                    .retrieve()
                    .body(RazorpayLink.class);

            if (created == null
                    || created.id() == null
                    || created.short_url() == null
                    || !"created".equals(created.status())
                    || created.amount() != amountPaise
                    || !"INR".equals(created.currency())) {

                throw new PaymentGatewayException(
                        "Unexpected Razorpay payment link response");
            }

            return created;

        } catch (HttpClientErrorException ex) {

            // Razorpay explicitly rejected the request.
            throw new ConfirmedRazorpayRejectionException(
                    "Razorpay rejected payment-link creation. HTTP status: "
                            + ex.getStatusCode(), ex);

        } catch (RestClientException ex) {

            // Network failures, timeouts and server-side errors
            // have uncertain outcomes.
            throw new PaymentGatewayException(
                    "Razorpay payment-link outcome is unknown", ex);
        }
    }

    public JsonNode fetchPaymentLink(String providerLinkId) {
        try {
            JsonNode response = client.get().uri("/payment_links/{id}", providerLinkId)
                    .retrieve().body(JsonNode.class);
            if (response == null) {
                throw new PaymentGatewayException("Empty Razorpay payment link response");
            }
            return response;
        } catch (RestClientException ex) {
            throw new PaymentGatewayException("Cannot fetch payment status from Razorpay", ex);
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record RazorpayLink(String id, String short_url,
                               String status, long amount, String currency)
    { }


    public Optional<RazorpayPaymentLink> findPaymentLinkByReferenceId(
            String referenceId) {

        JsonNode response = client.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/payment_links")
                        .queryParam("reference_id", referenceId)
                        .build())
                .retrieve()
                .body(JsonNode.class);
        System.out.println(
                "Razorpay reconciliation response: " + response
        );

        if (response == null || !response.path("payment_links").isArray()) {
            throw new PaymentGatewayException(
                    "Invalid Razorpay Payment Link lookup response"
            );
        }

        JsonNode items = response.path("payment_links");

        if (items.isEmpty()) {
            return Optional.empty();
        }

        if (items.size() > 1) {
            throw new PaymentGatewayException(
                    "Multiple Razorpay Payment Links found for reference: "
                            + referenceId
            );
        }

        JsonNode link = items.get(0);

        String returnedReferenceId =
                link.path("reference_id").asText();

        if (!referenceId.equals(returnedReferenceId)) {
            throw new PaymentGatewayException(
                    "Razorpay reference ID mismatch"
            );
        }

        String providerPaymentId = null;
        JsonNode payments = link.path("payments");

        if (payments.isArray() && !payments.isEmpty()) {
            providerPaymentId = payments.get(0)
                    .path("payment_id")
                    .asText(null);
        }

        return Optional.of(new RazorpayPaymentLink(
                link.path("id").asText(),
                returnedReferenceId,
                link.path("status").asText(),
                link.path("amount").asLong(),
                link.path("amount_paid").asLong(),
                link.path("currency").asText(),
                link.path("short_url").asText(),
                providerPaymentId
        ));
    }

}
