package com.example.payment.dto;

import java.math.BigDecimal;

/** Order Service returns its total in INR rupees; Payment Service converts it to paise. */
public record OrderPaymentSummary(
        String orderId,
        BigDecimal totalAmount,
        String currency,
        String orderStatus
) { }
