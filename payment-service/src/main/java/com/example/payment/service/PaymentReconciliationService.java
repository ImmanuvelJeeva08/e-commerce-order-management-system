package com.example.payment.service;

import com.example.payment.client.RazorpayClient;
import com.example.payment.domain.PaymentStatus;
import com.example.payment.dto.RazorpayPaymentLink;
import com.example.payment.entity.Payment;
import com.example.payment.repository.PaymentRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class PaymentReconciliationService {

    private static final Logger log =
            LoggerFactory.getLogger(PaymentReconciliationService.class);

    private final PaymentRepository payments;
    private final RazorpayClient razorpayClient;
    private final PaymentRecordService paymentRecordService;

    public PaymentReconciliationService(
            PaymentRepository payments,
            RazorpayClient razorpayClient,
            PaymentRecordService paymentRecordService) {

        this.payments = payments;
        this.razorpayClient = razorpayClient;
        this.paymentRecordService = paymentRecordService;
    }

//    @Scheduled(fixedDelayString = "${payment.reconciliation.fixed-delay:60000}")
    public void reconcileUnknownPayments() {

        List<Payment> unknownPayments =
                payments.findTop20ByStatusOrderByCreatedAtAsc(
                        PaymentStatus.NEEDS_RECONCILIATION
                );

        for (Payment payment : unknownPayments) {
            try {
                reconcile(payment);
            } catch (Exception ex) {
                log.error(
                        "Reconciliation failed for paymentId={}",
                        payment.getId(),
                        ex
                );
            }
        }
    }

    private void reconcile(Payment payment) {

        log.info(
                "Reconciling paymentId={}, orderId={}",
                payment.getId(),
                payment.getOrderId()
        );

        Optional<RazorpayPaymentLink> result =
                razorpayClient.findPaymentLinkByReferenceId(
                        payment.getId()
                );

        if (result.isEmpty()) {
            log.warn(
                    "No Razorpay Payment Link found yet for paymentId={}. "
                            + "Keeping NEEDS_RECONCILIATION.",
                    payment.getId()
            );
            return;
        }

        RazorpayPaymentLink link = result.get();

        if ("created".equals(link.status())) {

            paymentRecordService.recoverCreatedLink(
                    payment.getId(),
                    link
            );

            log.info(
                    "Recovered Payment Link for paymentId={}",
                    payment.getId()
            );

            return;
        }

        // Other statuses will be handled in the next reconciliation steps.
        log.warn(
                "Payment Link found for paymentId={} with status={}. "
                        + "Further reconciliation handling is required.",
                payment.getId(),
                link.status()
        );
    }
}

