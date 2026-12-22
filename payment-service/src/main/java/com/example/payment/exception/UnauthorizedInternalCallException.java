package com.example.payment.exception;

public class UnauthorizedInternalCallException extends RuntimeException {
    public UnauthorizedInternalCallException() { super("Internal service authentication failed"); }
}
