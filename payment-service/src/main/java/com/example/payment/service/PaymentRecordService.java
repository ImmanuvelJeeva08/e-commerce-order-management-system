package com.example.payment.service;

import com.example.payment.domain.PaymentStatus;
import com.example.payment.dto.PaymentLinkCreationFailedEvent;
import com.example.payment.dto.PaymentLinkClosedEvent;
import com.example.payment.dto.PaymentSucceededEvent;
import com.example.payment.dto.RazorpayPaymentLink;
import com.example.payment.entity.OutboxEvent;
import com.example.payment.entity.Payment;
import com.example.payment.entity.ProcessedWebhook;
import com.example.payment.exception.PaymentConflictException;
import com.example.payment.exception.PaymentNotFoundException;
import com.example.payment.exception.PaymentValidationException;
import com.example.payment.repository.OutboxEventRepository;
import com.example.payment.repository.PaymentRepository;
import com.example.payment.repository.ProcessedWebhookRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.UUID;

@Service
public class PaymentRecordService {
    private final PaymentRepository payments;
    private final ProcessedWebhookRepository processedWebhooks;
    private final OutboxEventRepository outbox;
    private final ObjectMapper mapper;

    public PaymentRecordService(PaymentRepository payments,
                                ProcessedWebhookRepository processedWebhooks,
                                OutboxEventRepository outbox, ObjectMapper mapper) {
        this.payments = payments;
        this.processedWebhooks = processedWebhooks;
        this.outbox = outbox;
        this.mapper = mapper;
    }

    @Transactional
    public Payment reserve(String orderId, BigDecimal amountRupees, String currency) {
        if (!"INR".equals(currency) || amountRupees == null || amountRupees.signum() <= 0) {
            throw new PaymentValidationException("Order amount and currency must be valid INR values");
        }
        long amountPaise;
        try { amountPaise = amountRupees.movePointRight(2).longValueExact(); }
        catch (ArithmeticException ex) { throw new PaymentValidationException("Order amount must have at most two decimal places"); }
        if (payments.findByOrderId(orderId).isPresent()) {
            throw new PaymentConflictException("Payment already exists for this order");
        }
        return payments.saveAndFlush(new Payment(orderId, amountPaise, currency));
    }

    @Transactional
    public void attachLink(String paymentId, String linkId, String url) {
        Payment payment = locked(paymentId);
        if (payment.getStatus() != PaymentStatus.CREATING) {
            throw new PaymentConflictException("Payment is not in CREATING state");
        }
        payment.attachLink(linkId, url);
    }

    @Transactional
    public void markLinkCreationUnknown(String paymentId) {
        Payment payment = locked(paymentId);
        if (payment.getStatus() == PaymentStatus.CREATING) {
            payment.markUnknown();
        }
    }

    /** Called only after signed payload (or API reconciliation) has been verified. */
    @Transactional
    public void settlePaid(String providerLinkId, String referenceId,
                           long amountPaise, long amountPaid, String currency,
                           String providerPaymentId, String eventId) {
        Payment payment = payments.findLockedByProviderLinkId(providerLinkId)
                .orElseThrow(() -> new PaymentNotFoundException("Unknown Payment Link: " + providerLinkId));
        if (!payment.getId().equals(referenceId)
                || payment.getAmountPaise() != amountPaise
                || amountPaid != amountPaise
                || !payment.getCurrency().equals(currency)
                || providerPaymentId == null || providerPaymentId.isBlank()) {
            throw new PaymentValidationException("Payment amount, currency or reference mismatch");
        }
        if (eventId != null && processedWebhooks.existsById(eventId)) { return; }
        if (payment.getStatus() != PaymentStatus.PAID) {
            payment.markPaid(providerPaymentId);
            String outboxId = UUID.randomUUID().toString();
            var event = new PaymentSucceededEvent(outboxId, payment.getOrderId(),
                    payment.getId(), providerPaymentId, amountPaise, currency, LocalDateTime.now());
            try {
                outbox.save(new OutboxEvent(
                        outboxId, "payment", payment.getOrderId(),
                        "payment-successful", mapper.writeValueAsString(event)
                ));
            } catch (JsonProcessingException ex) {
                throw new IllegalStateException("Unable to serialize payment event", ex);
            }
        }
        if (eventId != null) {
            processedWebhooks.save(new ProcessedWebhook(eventId, "payment_link.paid"));
        }
    }

    @Transactional
    public void markClosed(String providerLinkId, String referenceId, String eventId, String providerStatus) {
        Payment payment = payments.findLockedByProviderLinkId(providerLinkId)
                .orElseThrow(() -> new PaymentNotFoundException("Unknown Payment Link: " + providerLinkId));

        // Verify that this Payment Link belongs to this payment attempt.
        if (!payment.getId().equals(referenceId)) {
            throw new PaymentValidationException(
                    "Payment reference ID mismatch");
        }

        if (processedWebhooks.existsById(eventId)) { return; }

        boolean transitioned = false;
        if (payment.getStatus() != PaymentStatus.PAID) {
            if ("expired".equals(providerStatus) && payment.getStatus() != PaymentStatus.EXPIRED) {
                payment.markExpired();
                transitioned = true;
            } else if ("cancelled".equals(providerStatus) && payment.getStatus() != PaymentStatus.CANCELLED) {
                payment.markCancelled();
                transitioned = true;
            } else if (!"expired".equals(providerStatus) && !"cancelled".equals(providerStatus)) {
                throw new PaymentValidationException("Unsupported payment-link closed status");
            }
        }
        if (transitioned) {
            String outboxId = UUID.randomUUID().toString();
            var closedEvent = new PaymentLinkClosedEvent(
                    outboxId, payment.getId(), payment.getOrderId(), providerStatus, LocalDateTime.now());
            try {
                outbox.save(new OutboxEvent(
                        outboxId, "payment", payment.getOrderId(),
                        "payment-link-closed", mapper.writeValueAsString(closedEvent)));
            } catch (JsonProcessingException ex) {
                throw new IllegalStateException("Unable to serialize payment-link-closed event", ex);
            }
        }
        processedWebhooks.save(new ProcessedWebhook(eventId, "payment_link." + providerStatus));
    }

    private Payment locked(String paymentId) {
        return payments.findLockedById(paymentId)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found: " + paymentId));
    }

    @Transactional
    public void markLinkCreationFailed(String paymentId, String reason) {

        Payment payment = payments.findById(paymentId)
                .orElseThrow(() ->
                        new PaymentNotFoundException("Payment not found: " + paymentId));

        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new IllegalStateException(
                    "Cannot mark a paid payment as link creation failed");
        }

        if (payment.getStatus() == PaymentStatus.LINK_CREATION_FAILED) {
            return;
        }

        if (payment.getStatus() != PaymentStatus.CREATING) {
            throw new IllegalStateException(
                    "Cannot mark payment as failed from status: "
                            + payment.getStatus());
        }

        payment.markLinkCreationFailed();

        String outboxId = UUID.randomUUID().toString();
        LocalDateTime failedAt = LocalDateTime.now();

        var event = new PaymentLinkCreationFailedEvent(
                outboxId,
                payment.getId(),
                payment.getOrderId(),
                reason,
                failedAt
        );

        try {
            outbox.save(new OutboxEvent(
                    outboxId,
                    "payment",
                    payment.getOrderId(),
                    "payment-link-failed",
                    mapper.writeValueAsString(event)
            ));

        } catch (JsonProcessingException ex) {
            throw new IllegalStateException(
                    "Unable to serialize payment failure event", ex);
        }
    }


    @Transactional
    public void recoverCreatedLink(
            String paymentId,
            RazorpayPaymentLink link) {

        Payment payment = locked(paymentId);

        // Validate that Razorpay returned the original payment attempt.
        if (!payment.getId().equals(link.referenceId())) {
            throw new PaymentValidationException(
                    "Razorpay reference ID mismatch during reconciliation"
            );
        }

        if (link.id() == null || link.id().isBlank()
                || link.shortUrl() == null || link.shortUrl().isBlank()) {
            throw new PaymentValidationException(
                    "Razorpay returned an incomplete Payment Link"
            );
        }

        if (payment.getAmountPaise() != link.amount()
                || !payment.getCurrency().equals(link.currency())) {
            throw new PaymentValidationException(
                    "Payment amount or currency mismatch during reconciliation"
            );
        }

        if (!"created".equals(link.status())) {
            throw new PaymentValidationException(
                    "Expected a created Payment Link during recovery"
            );
        }

        // Idempotency: the same link may be recovered more than once.
        if (payment.getStatus() == PaymentStatus.PAYMENT_PENDING
                && link.id().equals(payment.getProviderLinkId())) {
            return;
        }

        // Never overwrite a payment that has already been settled.
        if (payment.getStatus() == PaymentStatus.PAID) {
            throw new PaymentConflictException(
                    "Payment is already PAID; cannot recover as PAYMENT_PENDING"
            );
        }

        if (payment.getStatus() != PaymentStatus.NEEDS_RECONCILIATION) {
            throw new PaymentConflictException(
                    "Cannot recover payment from status: " + payment.getStatus()
            );
        }

        payment.attachLink(link.id(), link.shortUrl());
    }

}
