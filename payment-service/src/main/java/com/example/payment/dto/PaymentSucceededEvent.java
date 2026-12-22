package com.example.payment.dto;

import java.time.Instant;
import java.time.LocalDateTime;

public record PaymentSucceededEvent(String eventId, String orderId,
                                    String paymentId, String providerPaymentId,
                                    long amountPaise, String currency,
                                    LocalDateTime paidAt) { }
