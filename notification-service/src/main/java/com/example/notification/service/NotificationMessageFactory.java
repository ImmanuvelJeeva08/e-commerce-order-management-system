package com.example.notification.service;
import com.example.notification.event.NotificationEvent;
import org.springframework.stereotype.Component;
import java.util.Map;

@Component
public class NotificationMessageFactory {

    public String subject(NotificationEvent e) {

        String orderId = e.orderId();

        return switch (e.eventType()) {

            case "REGISTRATION_COMPLETED" ->
                    "Welcome to ShopWave! Your account is ready";

            case "ORDER_PLACED" ->
                    "We've received your order | " + orderId;

            case "ORDER_CONFIRMED" ->
                    "Your order is confirmed! | " + orderId;

            case "ORDER_CANCELLED" ->
                    "Order cancellation update | " + orderId;

            case "PAYMENT_FAILED" ->
                    "Action required: Payment unsuccessful | " + orderId;

            case "PAYMENT_LINK_EXPIRED" ->
                    "Your payment link has expired | " + orderId;

            case "PAYMENT_LINK_CANCELLED" ->
                    "Payment link cancellation update | " + orderId;

            default ->
                    "An update about your ShopWave account";
        };
    }

    public String template(NotificationEvent e) {

        return switch (e.eventType()) {

            case "REGISTRATION_COMPLETED" ->
                    "email/registration-completed";

            case "ORDER_PLACED" ->
                    "email/order-placed";

            case "ORDER_CONFIRMED" ->
                    "email/order-confirmed";

            case "ORDER_CANCELLED" ->
                    "email/order-cancelled";

            case "PAYMENT_FAILED" ->
                    "email/payment-failed";

            case "PAYMENT_LINK_EXPIRED" ->
                    "email/payment-link-expired";

            case "PAYMENT_LINK_CANCELLED" ->
                    "email/payment-link-cancelled";

            default -> null;
        };
    }
}

