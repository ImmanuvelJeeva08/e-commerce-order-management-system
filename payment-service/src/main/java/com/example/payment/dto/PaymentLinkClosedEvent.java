package com.example.payment.dto;
import java.time.LocalDateTime;
public record PaymentLinkClosedEvent(String eventId, String paymentId, String orderId,
                                     String providerStatus, LocalDateTime closedAt) { }
