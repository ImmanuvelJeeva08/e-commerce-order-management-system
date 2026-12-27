package com.example.notification.provider;

import jakarta.mail.MessagingException;
import jakarta.mail.internet.MimeMessage;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

@Component
@ConditionalOnProperty(
        name = "app.providers.email",
        havingValue = "gmail"
)
public class GmailEmailSender implements EmailSender {

    private final JavaMailSender mailSender;
    private final String from;

    public GmailEmailSender(
            JavaMailSender mailSender,
            @Value("${spring.mail.username}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public DeliveryReceipt send(String to, String subject, String text) {
        try {
            MimeMessage message = mailSender.createMimeMessage();

            MimeMessageHelper helper = new MimeMessageHelper(
                    message,
                    true,
                    StandardCharsets.UTF_8.name()
            );

            helper.setFrom(from);
            helper.setTo(to);
            helper.setSubject(subject);

            // Send the Thymeleaf-rendered email as HTML.
            helper.setText(text, true);

            mailSender.send(message);

            return new DeliveryReceipt(
                    message.getMessageID(),
                    false
            );

        } catch (MessagingException ex) {
            throw new IllegalStateException(
                    "Failed to send email using Gmail SMTP", ex
            );
        }
    }
}