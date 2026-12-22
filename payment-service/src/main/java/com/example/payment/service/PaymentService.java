package com.example.payment.service;

import com.example.payment.client.OrderServiceClient;
import com.example.payment.client.RazorpayClient;
import com.example.payment.domain.PaymentStatus;
import com.example.payment.dto.PaymentLinkResponse;
import com.example.payment.dto.PaymentStatusResponse;
import com.example.payment.entity.Payment;
import com.example.payment.exception.*;
import com.example.payment.repository.PaymentRepository;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpServerErrorException;

@Service
public class PaymentService {
    private final PaymentRepository payments;
    private final PaymentRecordService paymentRecords;
    private final OrderServiceClient orderServiceClient;
    private final RazorpayClient razorpay;

    public PaymentService(PaymentRepository payments,
                          PaymentRecordService paymentRecords,
                          OrderServiceClient orderServiceClient,
                          RazorpayClient razorpay) {
        this.payments = payments;
        this.paymentRecords = paymentRecords;
        this.orderServiceClient = orderServiceClient;
        this.razorpay = razorpay;
    }

    public PaymentLinkResponse createOrGetLink(String orderId, String accessToken) {
        // Verify ownership and that the order is still awaiting payment even when a
        // payment record already exists. This prevents retrieving another customer's
        // existing checkout URL by guessing an order ID.
        var order = orderServiceClient.fetch(orderId, accessToken);

        var existing = payments.findByOrderId(orderId);
        if (existing.isPresent()) { return existingLink(existing.get()); }
        final Payment created;
        try {
            created = paymentRecords.reserve(orderId, order.totalAmount(), order.currency());
        } catch (DataIntegrityViolationException | PaymentConflictException ex) {
            return payments.findByOrderId(orderId).map(this::existingLink)
                    .orElseThrow(() -> new PaymentConflictException("Concurrent payment initialization; retry"));
        }

        try {
            var link = razorpay.createPaymentLink(
                    created.getId(),
                    orderId,
                    created.getAmountPaise()
            );

            paymentRecords.attachLink(
                    created.getId(),
                    link.id(),
                    link.short_url()
            );

            return existingLink(getRequired(orderId));
        } catch (ConfirmedRazorpayRejectionException ex) {

            paymentRecords.markLinkCreationFailed(
                    created.getId(),
                    ex.getMessage()
            );

            throw new PaymentGatewayException(
                    "Razorpay rejected payment-link creation", ex);

        } catch (RuntimeException ex) {

            // Never assume the link was not created.
            paymentRecords.markLinkCreationUnknown(created.getId());

            throw new PaymentGatewayException(
                    "Payment-link creation outcome is unknown; reconciliation required. "
                            + "Razorpay reference_id=" + created.getId(),
                    ex);
        }
    }

    public PaymentStatusResponse getStatus(String orderId, String accessToken) {
        orderServiceClient.verifyOwnership(orderId, accessToken);
        return getStatusUnchecked(orderId);
    }

    private PaymentStatusResponse getStatusUnchecked(String orderId) {
        Payment p = getRequired(orderId);
        return new PaymentStatusResponse(p.getId(), p.getOrderId(),
                p.getProviderPaymentId(), p.getStatus(), p.getAmountPaise(), p.getCurrency());
    }

    public PaymentStatusResponse reconcile(String orderId) {
        Payment p = getRequired(orderId);
        if (p.getStatus() == PaymentStatus.PAID) { return getStatusUnchecked(orderId); }
        if (p.getProviderLinkId() == null) {
            throw new PaymentConflictException("No provider link to reconcile; investigate reference " + p.getId());
        }
        JsonNode link = razorpay.fetchPaymentLink(p.getProviderLinkId());
        if (!p.getProviderLinkId().equals(link.path("id").asText())
                || !p.getId().equals(link.path("reference_id").asText())
                || p.getAmountPaise() != link.path("amount").asLong(-1)
                || !p.getCurrency().equals(link.path("currency").asText())) {
            throw new PaymentGatewayException("Provider payment link does not match stored payment");
        }
        if ("paid".equals(link.path("status").asText())) {
            String capturedPaymentId = null;
            JsonNode records = link.path("payments");
            if (records.isArray()) {
                for (JsonNode record : records) {
                    if ("captured".equals(record.path("status").asText())
                            && record.path("amount").asLong(-1) == p.getAmountPaise()) {
                        capturedPaymentId = record.path("payment_id").asText(null);
                        break;
                    }
                }
            }
            if (capturedPaymentId == null) {
                throw new PaymentGatewayException("Paid link does not expose a matching captured payment yet");
            }
            paymentRecords.settlePaid(p.getProviderLinkId(), p.getId(), p.getAmountPaise(),
                    link.path("amount_paid").asLong(-1), p.getCurrency(), capturedPaymentId, null);
        }
        return getStatusUnchecked(orderId);
    }

    private Payment getRequired(String orderId) {
        return payments.findByOrderId(orderId)
                .orElseThrow(() -> new PaymentNotFoundException("Payment not found for order " + orderId));
    }

    private PaymentLinkResponse existingLink(Payment p) {
        if (p.getStatus() == PaymentStatus.CREATING
                || p.getStatus() == PaymentStatus.NEEDS_RECONCILIATION) {
            throw new PaymentConflictException("Payment initialization is pending or needs reconciliation");
        }
        if (p.getStatus() == PaymentStatus.CANCELLED || p.getStatus() == PaymentStatus.EXPIRED) {
            throw new PaymentConflictException("Payment Link is closed; implement a new payment attempt for retry");
        }
        return new PaymentLinkResponse(p.getId(), p.getOrderId(), p.getProviderLinkId(),
                p.getCheckoutUrl(), p.getAmountPaise(), p.getCurrency(), p.getStatus());
    }
}
