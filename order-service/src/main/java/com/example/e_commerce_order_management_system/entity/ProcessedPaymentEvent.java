package com.example.e_commerce_order_management_system.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.Instant;
import java.time.LocalDateTime;

@Entity
@NoArgsConstructor
@Getter
@Table(name = "processed_payment_events")
public class ProcessedPaymentEvent {

    @Id
    @Column(name = "event_id", length = 100)
    private String eventId;

    @Column(nullable = false, length = 80)
    private String eventType;

    @Column(nullable = false)
    private String orderId;

    @Column(nullable = false)
    private LocalDateTime processedAt;

    public ProcessedPaymentEvent(String eventId, String orderId, String eventType) {
        this.eventId = eventId;
        this.eventType = eventType;
        this.orderId = orderId;
        this.processedAt = LocalDateTime.now();
    }
}
