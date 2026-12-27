package com.example.notification.service;

import com.example.notification.event.NotificationEvent;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.thymeleaf.context.Context;
import org.thymeleaf.TemplateEngine;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class EmailTemplateService {

    private final TemplateEngine templateEngine;
    private final NotificationMessageFactory messages;
    private final ObjectMapper objectMapper;

    @Value("${app.email.shop-url}")
    private String shopUrl;

    @Value("${app.email.support-email}")
    private String supportEmail;

    public String render( NotificationEvent event) {

        String template = messages.template(event);

        if (template == null) {
            throw new IllegalArgumentException(
                    "Unsupported email event: " + event.eventType()
            );
        }

        Context context = new Context(Locale.ENGLISH);

        context.setVariable("customerName", event.customerName());
        context.setVariable("orderId", event.orderId());
        context.setVariable("orderStatus", event.orderStatus());
        context.setVariable("totalAmount", event.totalAmount());
        context.setVariable("currency", event.currency());

        context.setVariable("shopUrl", shopUrl);
        context.setVariable("supportEmail", supportEmail);

        context.setVariable(
                "orderUrl",
                shopUrl + "/orders/" + event.orderId()
        );

        Map<String, String> details = event.details();

        if (details != null) {

            // Payment URL
            context.setVariable(
                    "paymentUrl",
                    details.get("paymentUrl")
            );

            // Deserialize order items JSON
            String itemsJson = details.get("items");

            if (itemsJson != null && !itemsJson.isBlank()) {
                try {
                    List<Map<String, Object>> items =
                            objectMapper.readValue(
                                    itemsJson,
                                    new TypeReference<List<Map<String, Object>>>() {}
                            );

                    context.setVariable("items", items);

                } catch (Exception ex) {
                    throw new IllegalArgumentException(
                            "Failed to parse order items for event: "
                                    + event.eventId(),
                            ex
                    );
                }
            } else {
                context.setVariable("items", List.of());
            }

        } else {
            context.setVariable("items", List.of());
        }

        return templateEngine.process(template, context);
    }
}

