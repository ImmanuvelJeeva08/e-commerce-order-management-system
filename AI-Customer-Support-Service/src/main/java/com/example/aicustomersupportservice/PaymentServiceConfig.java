package com.example.aicustomersupportservice;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class PaymentServiceConfig {
    @Bean
    public RestClient paymentRestClient(@Value("${payment.service.baseurl}") String url) {
        return RestClient.builder().baseUrl(url).build();
    }
}
