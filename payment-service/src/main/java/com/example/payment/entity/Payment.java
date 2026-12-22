package com.example.payment.entity;

import com.example.payment.domain.PaymentStatus;
import jakarta.persistence.*;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(name = "payments", uniqueConstraints = {
        @UniqueConstraint(name = "uk_payments_order_id", columnNames = "order_id"),
        @UniqueConstraint(name = "uk_payments_link_id", columnNames = "provider_link_id")
})
public class Payment {
    @Id
    @Column(columnDefinition = "char(36)")
    private String id;

    @Column(name = "order_id", nullable = false, length = 100)
    private String orderId;

    @Column(name = "provider_link_id", length = 80)
    private String providerLinkId;

    @Column(name = "provider_payment_id", length = 80)
    private String providerPaymentId;

    @Column(name = "checkout_url", length = 512)
    private String checkoutUrl;

    @Column(name = "amount_paise", nullable = false)
    private long amountPaise;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private PaymentStatus status;

    @Version
    private long version;

    @Column(nullable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    private LocalDateTime paidAt;

    protected Payment() { }

    public Payment(String orderId, long amountPaise, String currency) {
        this.id = UUID.randomUUID().toString();
        this.orderId = orderId;
        this.amountPaise = amountPaise;
        this.currency = currency;
        this.status = PaymentStatus.CREATING;
    }

    @PrePersist
    public void beforeInsert() {
        this.createdAt = LocalDateTime.now();
        this.updatedAt = this.createdAt;
    }

    @PreUpdate
    public void beforeUpdate() {
        this.updatedAt = LocalDateTime.now();
    }

    public void attachLink(String linkId, String url) {
        this.providerLinkId = linkId;
        this.checkoutUrl = url;
        this.status = PaymentStatus.PAYMENT_PENDING;
    }

    public void markUnknown() { this.status = PaymentStatus.NEEDS_RECONCILIATION; }

    public void markPaid(String providerPaymentId) {
        this.providerPaymentId = providerPaymentId;
        this.status = PaymentStatus.PAID;
        this.paidAt = LocalDateTime.now();
    }

    public void markExpired() { this.status = PaymentStatus.EXPIRED; }
    public void markCancelled() { this.status = PaymentStatus.CANCELLED; }
    public void markLinkCreationFailed() { this.status = PaymentStatus.LINK_CREATION_FAILED; }


    public String getId() { return id; }
    public String getOrderId() { return orderId; }
    public String getProviderLinkId() { return providerLinkId; }
    public String getProviderPaymentId() { return providerPaymentId; }
    public String getCheckoutUrl() { return checkoutUrl; }
    public long getAmountPaise() { return amountPaise; }
    public String getCurrency() { return currency; }
    public PaymentStatus getStatus() { return status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public LocalDateTime getPaidAt() { return paidAt; }
}
