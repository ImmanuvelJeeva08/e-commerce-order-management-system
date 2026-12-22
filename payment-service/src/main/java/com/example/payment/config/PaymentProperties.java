package com.example.payment.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "payment")
public record PaymentProperties(
        Razorpay razorpay,
        OrderService orderService,
        String internalToken,
        Kafka kafka) {

    public record Razorpay(String keyId, String keySecret,
                           String webhookSecret, String callbackUrl) { }
    public record OrderService(String baseUrl, String token) { }
    public record Kafka(String successTopic) { }
}
