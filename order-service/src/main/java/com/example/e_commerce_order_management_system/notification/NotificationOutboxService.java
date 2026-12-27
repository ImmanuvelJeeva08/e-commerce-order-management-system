package com.example.e_commerce_order_management_system.notification;

import com.example.e_commerce_order_management_system.entity.NotificationOutboxEvent;
import com.example.e_commerce_order_management_system.event.NotificationEvent;
import com.example.e_commerce_order_management_system.entity.Order;
import com.example.e_commerce_order_management_system.entity.User;
import com.example.e_commerce_order_management_system.repository.NotificationOutboxRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class NotificationOutboxService {
    private final NotificationOutboxRepository repository;
    private final ObjectMapper mapper;
    public NotificationOutboxService(NotificationOutboxRepository repository, ObjectMapper mapper) {
        this.repository=repository; this.mapper=mapper;
    }
    public void registrationCompleted(User user) {
        enqueue(new NotificationEvent(UUID.randomUUID().toString(), "REGISTRATION_COMPLETED", LocalDateTime.now(),
                user.getUuid(), user.getName(), user.getEmail(), user.getMobileNumber(), null, null, null, "INR",
                Map.of("name", safe(user.getName()))));
    }
    public void orderEvent(
            String eventType,
            Order order,
            Map<String, String> extra) {

        User user = order.getCustomer().getUser();

        Map<String, String> details = new LinkedHashMap<>();

        if (extra != null) {
            details.putAll(extra);
        }

        List<Map<String, Object>> items = order.getOrderItems().stream()
                .map(i -> Map.<String, Object>of(
                        "productName", i.getProduct().getName(),
                        "quantity", i.getQuantity(),
                        "unitPrice", i.getPrice()
                ))
                .toList();

        try {
            details.put("items", mapper.writeValueAsString(items));

            enqueue(new NotificationEvent(
                    UUID.randomUUID().toString(),
                    eventType,
                    LocalDateTime.now(),
                    user.getUuid(),
                    user.getName(),
                    user.getEmail(),
                    user.getMobileNumber(),
                    order.getUuid(),
                    order.getOrderStatus().name(),
                    order.getTotalAmount(),
                    "INR",
                    details
            ));

        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Could not create order notification",
                    ex
            );
        }
    }

    private void enqueue(NotificationEvent event) {

        try {
            repository.save(
                    new NotificationOutboxEvent(
                            event.eventId(),
                            mapper.writeValueAsString(event)
                    )
            );

        } catch (Exception ex) {
            throw new IllegalStateException(
                    "Could not serialize notification event",
                    ex
            );
        }
    }
    private String safe(String value) { return value == null ? "" : value; }
}
