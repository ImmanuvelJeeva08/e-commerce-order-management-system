package com.example.payment.security;

import com.example.payment.config.PaymentProperties;
import com.example.payment.exception.UnauthorizedInternalCallException;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

//@Component
//public class InternalAccessGuard {
//    private final PaymentProperties properties;
//    public InternalAccessGuard(PaymentProperties properties) { this.properties = properties; }
//
//    public void requireToken(String headerValue) {
//        String expected = properties.internalToken();
//        if (expected == null || expected.isBlank() || headerValue == null
//                || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
//                                          headerValue.getBytes(StandardCharsets.UTF_8))) {
//            throw new UnauthorizedInternalCallException();
//        }
//    }
//}
