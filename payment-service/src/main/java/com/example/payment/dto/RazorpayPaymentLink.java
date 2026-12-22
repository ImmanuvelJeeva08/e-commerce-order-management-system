package com.example.payment.dto;

public record RazorpayPaymentLink(
        String id,
        String referenceId,
        String status,
        long amount,
        long amountPaid,
        String currency,
        String shortUrl,
        String providerPaymentId
) {
}
