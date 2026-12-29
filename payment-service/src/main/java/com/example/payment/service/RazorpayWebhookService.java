package com.example.payment.service;

import com.example.payment.exception.PaymentValidationException;
import com.example.payment.security.RazorpaySignatureVerifier;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import java.io.IOException;
import java.util.Set;

@Service
public class RazorpayWebhookService {
    private final RazorpaySignatureVerifier signatureVerifier;
    private final PaymentRecordService records;
    private final ObjectMapper mapper;

    public RazorpayWebhookService(RazorpaySignatureVerifier signatureVerifier,
                                 PaymentRecordService records,
                                 ObjectMapper mapper) {
        this.signatureVerifier = signatureVerifier;
        this.records = records;
        this.mapper = mapper;
    }


    public void handle(byte[] rawBody, String signature, String eventId) {

        // 1. Verify Razorpay signature using the webhook secret.
        signatureVerifier.verify(rawBody, signature);

        // 2. Validate Razorpay event ID.
        if (eventId == null || eventId.isBlank() || eventId.length() > 100) {
            throw new PaymentValidationException(
                    "Missing or invalid X-Razorpay-Event-Id");
        }

        // 3. Parse the original webhook payload.
        JsonNode root;

        try {
            root = mapper.readTree(rawBody);
        } catch (IOException ex) {
            throw new PaymentValidationException("Invalid webhook JSON");
        }

        if (!root.hasNonNull("event") || !root.get("event").isTextual()) {
            throw new PaymentValidationException("Invalid webhook event");
        }
        String event = root.path("event").asText("");

        if (event.isBlank()) {
            throw new PaymentValidationException("Webhook event missing");
        }

        // 4. Ignore events that this service does not process.
        if (!Set.of(
                "payment_link.paid",
                "payment_link.expired",
                "payment_link.cancelled"
        ).contains(event)) {
            return;
        }

        // 5. Extract Payment Link entity.
        JsonNode link = root.path("payload")
                .path("payment_link")
                .path("entity");

        String linkId = link.path("id").asText("");
        String referenceId = link.path("reference_id").asText("");

        if (linkId.isBlank() || referenceId.isBlank()) {
            throw new PaymentValidationException(
                    "Payment Link ID or reference ID missing");
        }

        // 6. Handle successful payment.
        if ("payment_link.paid".equals(event)) {

            JsonNode payment = root.path("payload")
                    .path("payment")
                    .path("entity");

            String paymentId = payment.path("id").asText("");

            long linkAmount = link.path("amount").asLong(-1);
            long amountPaid = link.path("amount_paid").asLong(-1);
            long paymentAmount = payment.path("amount").asLong(-1);

            String linkCurrency = link.path("currency").asText("");
            String paymentCurrency = payment.path("currency").asText("");

            boolean validPayment =
                    "paid".equals(link.path("status").asText())
                            && "captured".equals(payment.path("status").asText())
                            && payment.path("captured").asBoolean(false)
                            && !paymentId.isBlank()
                            && linkAmount > 0
                            && amountPaid == linkAmount
                            && paymentAmount == linkAmount
                            && "INR".equals(linkCurrency)
                            && linkCurrency.equals(paymentCurrency);

            if (!validPayment) {
                throw new PaymentValidationException(
                        "Payment Link must have a fully captured payment");
            }

            records.settlePaid(
                    linkId,
                    referenceId,
                    linkAmount,
                    amountPaid,
                    linkCurrency,
                    paymentId,
                    eventId
            );

            return;
        }

        // 7. Handle expired or cancelled Payment Links.
        String expectedStatus =
                "payment_link.expired".equals(event)
                        ? "expired"
                        : "cancelled";

        if (!expectedStatus.equals(link.path("status").asText())) {
            throw new PaymentValidationException(
                    "Payment Link status mismatch");
        }

        records.markClosed(linkId, referenceId, eventId, expectedStatus);
    }

}
