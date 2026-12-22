package com.example.e_commerce_order_management_system.eventlistener;

import com.example.e_commerce_order_management_system.event.PaymentSucceededEvent;
import com.example.e_commerce_order_management_system.service.OrderServiceImpl;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.stereotype.Component;

@Component
public class PaymentSucceededListener {

    private final OrderServiceImpl orderService;

    public PaymentSucceededListener(
            OrderServiceImpl orderService) {
        this.orderService = orderService;
    }

    @KafkaListener(topics = "payment-successful", groupId = "order-service")
    public void consume(PaymentSucceededEvent event,  Acknowledgment ack) {

        System.out.println("Received PaymentSucceeded event for order: " + event.orderId());

        orderService.markAsPaid(event);
        ack.acknowledge();
    }
}
