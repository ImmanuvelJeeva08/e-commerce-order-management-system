package com.example.payment.exception;

public class ConfirmedRazorpayRejectionException extends RuntimeException {

    public ConfirmedRazorpayRejectionException(String message, Throwable cause) {
        super(message, cause);
    }

    public ConfirmedRazorpayRejectionException(String message) {
    }
}
