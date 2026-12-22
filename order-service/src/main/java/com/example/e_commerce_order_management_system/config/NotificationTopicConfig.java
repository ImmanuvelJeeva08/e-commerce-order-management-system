package com.example.e_commerce_order_management_system.config;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
@Configuration
public class NotificationTopicConfig {
    @Bean public NewTopic notificationEventsTopic() { return new NewTopic("notification-events", 3, (short) 1); }
}
