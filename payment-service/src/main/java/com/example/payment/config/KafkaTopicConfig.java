package com.example.payment.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class KafkaTopicConfig {
    @Bean
    NewTopic paymentSuccessfulTopic(PaymentProperties properties) {
        return new NewTopic(properties.kafka().successTopic(), 3, (short) 1);
    }
}
