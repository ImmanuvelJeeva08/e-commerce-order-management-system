package com.example.e_commerce_order_management_system.eventlistener;

import com.example.e_commerce_order_management_system.enums.OrderStatus;
import com.example.e_commerce_order_management_system.event.PaymentLinkClosedEvent;
import com.example.e_commerce_order_management_system.service.OrderServiceImpl;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class PaymentLinkClosedListener {

    private final OrderServiceImpl orderService;
    private final ObjectMapper objectMapper;

    public PaymentLinkClosedListener(
            OrderServiceImpl orderService,
            ObjectMapper objectMapper) {
        this.orderService = orderService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = "payment-link-closed",
            groupId = "order-service",
            containerFactory = "paymentFailureKafkaListenerContainerFactory"
    )
    public void consume(String message, Acknowledgment ack) {

        PaymentLinkClosedEvent event =
                objectMapper.readValue(message, PaymentLinkClosedEvent.class);

        OrderStatus terminalStatus = switch (event.providerStatus()) {
            case "expired" -> OrderStatus.PAYMENT_EXPIRED;
            case "cancelled" -> OrderStatus.PAYMENT_CANCELLED;
            default -> throw new IllegalArgumentException(
                    "Unsupported Payment Link closed status: " + event.providerStatus());
        };

        orderService.closePaymentAndRestoreInventory(
                event.orderId(),
                event.eventId(),
                terminalStatus,
                "PaymentLinkClosed"
        );

        ack.acknowledge();
    }
}
