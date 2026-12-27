package com.example.notification.service;

import com.example.notification.provider.DeliveryReceipt;
import com.example.notification.repository.NotificationDeliveryRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class NotificationDeliveryStateService {

    @Value("${app.delivery.max-attempts:6}")
    private int maxAttempts;

    private final NotificationDeliveryRepository repository;

    public NotificationDeliveryStateService(
            NotificationDeliveryRepository repository) {
        this.repository = repository;
    }

    @Transactional
    protected void markSent(String id, DeliveryReceipt receipt){
        repository.findById(id).
                ifPresent(d->{
                    d.sent(receipt.providerMessageId(),receipt.simulated());
                    repository.save(d);
                });
    }

    @Transactional protected void markFailed(String id,Exception ex){
        repository.findById(id).ifPresent(d->{
            d.failed(ex.getMessage(),maxAttempts);
            repository.save(d);
        });
    }
}
