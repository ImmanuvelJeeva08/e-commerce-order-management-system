package com.example.payment.security;

import com.example.payment.config.PaymentProperties;
import com.example.payment.exception.InvalidWebhookSignatureException;
import org.junit.jupiter.api.Test;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.util.HexFormat;
import static org.junit.jupiter.api.Assertions.*;

class RazorpaySignatureVerifierTest {
    @Test
    void acceptsValidSignatureAndRejectsTampering() throws Exception {
        String secret = "demo-webhook-secret";
        var settings = new PaymentProperties(
                new PaymentProperties.Razorpay("test", "unused", secret, "https://example.com"),
                new PaymentProperties.OrderService("http://localhost", "unused"),
                "secret", new PaymentProperties.Kafka("payment-successful"));
        var verifier = new RazorpaySignatureVerifier(settings);
        byte[] body = "{\"event\":\"payment_link.paid\"}".getBytes(StandardCharsets.UTF_8);
        Mac mac = Mac.getInstance("HmacSHA256");
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
        String signature = HexFormat.of().formatHex(mac.doFinal(body));

        assertDoesNotThrow(() -> verifier.verify(body, signature));
        assertThrows(InvalidWebhookSignatureException.class,
                () -> verifier.verify("tampered".getBytes(StandardCharsets.UTF_8), signature));
    }
}
