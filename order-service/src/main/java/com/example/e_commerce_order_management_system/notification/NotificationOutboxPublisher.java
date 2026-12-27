package com.example.e_commerce_order_management_system.notification;

import com.example.e_commerce_order_management_system.entity.NotificationOutboxEvent;
import com.example.e_commerce_order_management_system.repository.NotificationOutboxRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.concurrent.TimeUnit;

@Component
public class NotificationOutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(NotificationOutboxPublisher.class);
    private final NotificationOutboxRepository repository;
    private final KafkaTemplate<Object,Object> kafka;
    @Value("${app.notification.kafka-topic:notification-events}") private String topic;
    public NotificationOutboxPublisher(NotificationOutboxRepository repository, KafkaTemplate<Object,Object> kafka) {
        this.repository=repository; this.kafka=kafka;
    }
    @Scheduled(fixedDelayString="${app.notification.outbox-delay-ms:60000}")
    public void publishPending() {
        for (NotificationOutboxEvent event : repository.findTop50ByPublishedFalseOrderByCreatedAtAsc()) {
            try {
                System.out.println("Event Polled =" +event.getId());
                kafka.send(topic, event.getId(), event.getPayload()).get(8, TimeUnit.SECONDS);
                markPublished(event.getId());
            } catch (Exception ex) {
                log.warn("Notification outbox publish failed for {}: {}", event.getId(), ex.toString());
                break;
            }
        }
    }
    @Transactional
    protected void markPublished(String id) {
        repository.findById(id)
                .ifPresent(event -> {
                    event.markPublished();
                    repository.save(event);
                });
    }
}
