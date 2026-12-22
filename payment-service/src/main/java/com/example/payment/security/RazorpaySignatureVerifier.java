package com.example.payment.security;

import com.example.payment.config.PaymentProperties;
import com.example.payment.exception.InvalidWebhookSignatureException;
import org.springframework.stereotype.Component;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.HexFormat;

@Component
public class RazorpaySignatureVerifier {
    private final PaymentProperties properties;

    public RazorpaySignatureVerifier(PaymentProperties properties) {
        this.properties = properties;
    }

    /** Webhook signature: HMAC_SHA256(raw bytes, webhook secret), lowercase hex. */
    public void verify(byte[] rawBody, String receivedSignature) {
        String webhookSecret = properties.razorpay().webhookSecret();
        if (webhookSecret == null || webhookSecret.isBlank()
                || receivedSignature == null || receivedSignature.isBlank()) {
            throw new InvalidWebhookSignatureException();
        }
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] expected = mac.doFinal(rawBody);
            byte[] received = HexFormat.of().parseHex(receivedSignature.trim());
            if (!MessageDigest.isEqual(expected, received)) {
                throw new InvalidWebhookSignatureException();
            }
        } catch (IllegalArgumentException ex) {
            throw new InvalidWebhookSignatureException();
        } catch (java.security.GeneralSecurityException ex) {
            throw new IllegalStateException("Webhook signature verifier unavailable", ex);
        }
    }
}
