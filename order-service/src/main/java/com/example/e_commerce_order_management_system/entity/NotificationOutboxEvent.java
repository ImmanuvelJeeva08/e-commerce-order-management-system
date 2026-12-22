package com.example.e_commerce_order_management_system.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "notification_outbox", indexes = @Index(name="idx_notification_outbox_pending", columnList="published, created_at"))
public class NotificationOutboxEvent {
    @Id @Column(length=36) private String id;
    @Lob @Column(nullable=false, columnDefinition="LONGTEXT") private String payload;
    @Column(nullable=false) private boolean published = false;
    @Column(nullable=false) private LocalDateTime createdAt;
    private LocalDateTime publishedAt;
    protected NotificationOutboxEvent() { }
    public NotificationOutboxEvent(String id, String payload) {
        this.id=id; this.payload=payload; this.createdAt=LocalDateTime.now();
    }
    public String getId(){return id;}
    public String getPayload(){return payload;}
    public boolean isPublished(){return published;}
    public LocalDateTime getCreatedAt(){return createdAt;}
    public void markPublished(){this.published=true; this.publishedAt=LocalDateTime.now();}
}
