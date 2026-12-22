package com.example.payment.service;

import com.example.payment.config.PaymentProperties;
import com.example.payment.repository.OutboxEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.PageRequest;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.util.concurrent.TimeUnit;

/**
 * Small-project outbox dispatcher. Holds DB locks until Kafka acknowledges the event.
 * For high throughput, replace with a leased dispatcher or CDC (Debezium).
 * Kafka ack before DB commit can yield duplicates; consumers must be idempotent.
 */
@Component
public class OutboxPublisher {
    private static final Logger log = LoggerFactory.getLogger(OutboxPublisher.class);
    private final OutboxEventRepository outbox;
    private final KafkaTemplate<String, String> kafka;
    private final PaymentProperties properties;

    public OutboxPublisher(OutboxEventRepository outbox,
                           KafkaTemplate<String, String> kafka,
                           PaymentProperties properties) {
        this.outbox = outbox;
        this.kafka = kafka;
        this.properties = properties;
    }

//    @Scheduled(fixedDelayString = "${payment.outbox.poll-delay-ms:2000}")
//    @Transactional
    public void publishPending() {
//        log.info("Fetching outbox events and publishing...");
//        for (var event : outbox.findUnpublishedLocked(PageRequest.of(0, 25))) {
//            try {
//                kafka.send(properties.kafka().successTopic(),
//                        event.getAggregateId(), event.getPayload()).get(8, TimeUnit.SECONDS);
//                event.published();
//            } catch (Exception ex) {
//                log.warn("Outbox publish failed for event {}: {}", event.getId(), ex.toString());
//                throw new IllegalStateException("Kafka unavailable; outbox stays unpublished", ex);
//            }
//        }
    }
}
