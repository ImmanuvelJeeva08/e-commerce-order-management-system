package com.example.payment.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import java.net.http.HttpClient;
import java.time.Duration;

@Configuration
public class ClientConfig {
    @Bean("razorpayRestClient")
    RestClient razorpayRestClient(RestClient.Builder builder, PaymentProperties properties) {
        var api = properties.razorpay();
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5)).build());
        factory.setReadTimeout(Duration.ofSeconds(10));
        return builder.clone().baseUrl("https://api.razorpay.com/v1")
                .requestFactory(factory)
                .defaultHeaders(headers -> headers.setBasicAuth(api.keyId(), api.keySecret()))
                .build();
    }

    @Bean("orderRestClient")
    RestClient orderRestClient(RestClient.Builder builder, PaymentProperties properties) {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3)).build());
        factory.setReadTimeout(Duration.ofSeconds(5));
        return builder.clone().baseUrl(properties.orderService().baseUrl())
                .requestFactory(factory).build();
    }
}
