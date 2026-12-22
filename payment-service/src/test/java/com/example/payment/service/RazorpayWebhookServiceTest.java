package com.example.payment.service;

import com.example.payment.exception.PaymentValidationException;
import com.example.payment.security.RazorpaySignatureVerifier;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RazorpayWebhookServiceTest {
    @Test
    void validPaidWebhookDelegatesToTransactionalProcessor() {
        var signatureVerifier = mock(RazorpaySignatureVerifier.class);
        var records = mock(PaymentRecordService.class);
        var handler = new RazorpayWebhookService(signatureVerifier, records, new ObjectMapper());
        String json = """
                {
                  "event": "payment_link.paid",
                  "payload": {
                    "payment_link": {"entity": {
                      "id":"plink_123", "reference_id":"local-uuid", "status":"paid",
                      "amount":50000, "amount_paid":50000, "currency":"INR"
                    }},
                    "payment": {"entity": {
                      "id":"pay_123", "status":"captured", "captured":true,
                      "amount":50000, "currency":"INR"
                    }}
                  }
                }
                """;
        handler.handle(json.getBytes(java.nio.charset.StandardCharsets.UTF_8), "fake", "evt_123");
        verify(records).settlePaid("plink_123", "local-uuid", 50000L, 50000L,
                "INR", "pay_123", "evt_123");
    }

    @Test
    void rejectsUncapturedPayment() {
        var signatureVerifier = mock(RazorpaySignatureVerifier.class);
        var records = mock(PaymentRecordService.class);
        var handler = new RazorpayWebhookService(signatureVerifier, records, new ObjectMapper());
        String json = """
                {"event":"payment_link.paid","payload":{
                 "payment_link":{"entity":{"id":"plink_123","status":"paid","amount":50000,"amount_paid":50000,"currency":"INR"}},
                 "payment":{"entity":{"id":"pay_123","status":"authorized","captured":false,"amount":50000,"currency":"INR"}}
                }}
                """;
        assertThrows(PaymentValidationException.class,
                () -> handler.handle(json.getBytes(java.nio.charset.StandardCharsets.UTF_8), "fake", "evt_123"));
        verifyNoInteractions(records);
    }
}
