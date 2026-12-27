package com.example.notification.provider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import java.util.Map;

@Component
@ConditionalOnProperty(
        name = "app.providers.email",
        havingValue = "resend"
)
public class ResendEmailSender implements EmailSender {

    private final RestClient client;
    private final String from;

    public ResendEmailSender(
            @Value("${app.resend.api-key}") String key,
            @Value("${app.resend.from}") String from) {

        if (!StringUtils.hasText(key)) {
            throw new IllegalStateException("RESEND_API_KEY is not configured");
        }

        if (!StringUtils.hasText(from)) {
            throw new IllegalStateException("RESEND_FROM is not configured");
        }

        this.from = from;

        this.client = RestClient.builder()
                .baseUrl("https://api.resend.com")
                .defaultHeader("Authorization", "Bearer " + key)
                .build();
    }

    @Override
    public DeliveryReceipt send(
            String to,
            String subject,
            String html) {

        Map<?, ?> response = client.post()
                .uri("/emails")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of(
                        "from", from,
                        "to", new String[]{to},
                        "subject", subject,
                        "html", html
                ))
                .retrieve()
                .body(Map.class);

        Object id = response == null ? null : response.get("id");

        return new DeliveryReceipt(
                id == null ? null : id.toString(),
                false
        );
    }
}
