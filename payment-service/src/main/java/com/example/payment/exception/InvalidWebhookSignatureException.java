package com.example.payment.exception;

public class InvalidWebhookSignatureException extends RuntimeException {
    public InvalidWebhookSignatureException() { super("Invalid Razorpay webhook signature"); }
}
