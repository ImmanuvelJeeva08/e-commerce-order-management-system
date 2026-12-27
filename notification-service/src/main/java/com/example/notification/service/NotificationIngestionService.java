package com.example.notification.service;
import com.example.notification.domain.NotificationChannel;
import com.example.notification.entity.NotificationDelivery;
import com.example.notification.event.NotificationEvent;
import com.example.notification.repository.NotificationDeliveryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationIngestionService {

    private final NotificationDeliveryRepository repository;
    private final NotificationMessageFactory messages;
    private final EmailTemplateService emailTemplateService;

    public NotificationIngestionService(
            NotificationDeliveryRepository repository,
            NotificationMessageFactory messages,
            EmailTemplateService emailTemplateService) {

        this.repository = repository;
        this.messages = messages;
        this.emailTemplateService = emailTemplateService;
    }

    @Transactional
    public void ingest(NotificationEvent event) {

        if (event == null
                || event.eventId() == null
                || event.eventId().isBlank()
                || event.eventType() == null) {

            throw new IllegalArgumentException(
                    "Invalid notification event"
            );
        }

        String subject = messages.subject(event);

        // EMAIL
        if (event.email() != null
                && !event.email().isBlank()
                && !repository.existsByEventIdAndChannel(
                event.eventId(),
                NotificationChannel.EMAIL)) {

            String emailBody = emailTemplateService.render( event);

            NotificationDelivery emailDelivery =
                    new NotificationDelivery(
                            event.eventId(),
                            NotificationChannel.EMAIL,
                            event.email(),
                            subject,
                            emailBody
                    );

            repository.save(emailDelivery);
        }

        // SMS
//        if (event.mobileNumber() != null
//                && !event.mobileNumber().isBlank()
//                && !repository.existsByEventIdAndChannel(
//                event.eventId(),
//                NotificationChannel.SMS)) {
//
//            String smsBody = messages.body(event);
//
//            NotificationDelivery smsDelivery =
//                    new NotificationDelivery(
//                            event.eventId(),
//                            NotificationChannel.SMS,
//                            event.mobileNumber(),
//                            subject,
//                            smsBody
//                    );
//
//            repository.save(smsDelivery);
//        }
    }
}
