package com.example.notification.messaging;
import com.example.notification.event.NotificationEvent;
import com.example.notification.service.NotificationIngestionService;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class NotificationEventListener {

    private final NotificationIngestionService ingestionService;

    public NotificationEventListener(
            NotificationIngestionService ingestionService) {
        this.ingestionService = ingestionService;
    }

    @KafkaListener(
            topics = "${app.kafka.topic:notification-events}",
            groupId = "notification-service",
            containerFactory = "notificationKafkaListenerContainerFactory"
    )
    public void consume(
            NotificationEvent event,
            Acknowledgment acknowledgment) {
        System.out.println("Event Received = "+event.email());
        ingestionService.ingest(event);

        // Acknowledge only after the database transaction succeeds.
        acknowledgment.acknowledge();
    }
}
