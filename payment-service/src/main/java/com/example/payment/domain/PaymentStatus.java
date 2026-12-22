package com.example.payment.domain;

public enum PaymentStatus {
    CREATING,
    PAYMENT_PENDING,
    LINK_CREATION_FAILED,
    PAID,
    EXPIRED,
    CANCELLED,
    NEEDS_RECONCILIATION
}
