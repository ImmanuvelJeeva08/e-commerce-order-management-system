package com.example.e_commerce_order_management_system.eventlistener;

import com.example.e_commerce_order_management_system.event.PaymentSucceededEvent;
import com.example.e_commerce_order_management_system.service.OrderServiceImpl;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

@Component
public class PaymentSucceededListener {

    private final OrderServiceImpl orderService;
    private final ObjectMapper objectMapper;

    public PaymentSucceededListener(
            OrderServiceImpl orderService,
            ObjectMapper objectMapper) {
        this.orderService = orderService;
        this.objectMapper = objectMapper;
    }

    @KafkaListener(
            topics = "payment-successful",
            groupId = "order-service",
            containerFactory = "paymentFailureKafkaListenerContainerFactory"
    )
    public void consume(String message, Acknowledgment ack) {

        JsonNode root = objectMapper.readTree(message);
        JsonNode payload = root.path("payload");

        if (payload.isMissingNode() || payload.isNull()) {
            throw new IllegalArgumentException(
                    "Missing payload in payment-successful Kafka event"
            );
        }

        PaymentSucceededEvent event =
                objectMapper.treeToValue(payload, PaymentSucceededEvent.class);

        System.out.println(
                "Received PaymentSucceeded event for order: " + event.orderId()
        );

        orderService.markAsPaid(event);

        ack.acknowledge();
    }
}
