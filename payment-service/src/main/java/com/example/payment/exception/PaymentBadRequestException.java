package com.example.payment.exception;

public class PaymentBadRequestException extends RuntimeException{
    public PaymentBadRequestException(String message) {
        super(message);
    }
}
