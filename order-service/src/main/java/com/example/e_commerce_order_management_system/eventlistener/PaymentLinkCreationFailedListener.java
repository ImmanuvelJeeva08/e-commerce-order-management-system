package com.example.e_commerce_order_management_system.eventlistener;

import com.example.e_commerce_order_management_system.event.PaymentLinkCreationFailedEvent;
import com.example.e_commerce_order_management_system.event.PaymentSucceededEvent;
import com.example.e_commerce_order_management_system.service.OrderServiceImpl;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

@Component
public class PaymentLinkCreationFailedListener {

    private final OrderServiceImpl orderService;
    private final ObjectMapper objectMapper;

    public PaymentLinkCreationFailedListener(OrderServiceImpl orderService, ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
        this.orderService = orderService;
    }

    @KafkaListener(
            topics = "payment-link-failed",
            groupId = "order-service",
            containerFactory = "paymentFailureKafkaListenerContainerFactory"
    )
    public void consume(String message, Acknowledgment ack) {

        PaymentLinkCreationFailedEvent event =
                objectMapper.readValue(
                        message,
                        PaymentLinkCreationFailedEvent.class
                );

        System.out.println(
                "Received PaymentLinkCreationFailedEvent for order: "
                        + event.orderId()
        );
        orderService.failPaymentAndRestoreInventory(
                event.orderId(),
                event.eventId()
        );

        ack.acknowledge();
    }
}
