package com.example.payment.repository;

import com.example.payment.domain.PaymentStatus;
import com.example.payment.entity.Payment;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PaymentRepository extends JpaRepository<Payment, String> {
    Optional<Payment> findByOrderId(String orderId);
    Optional<Payment> findByProviderLinkId(String providerLinkId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.id = :id")
    Optional<Payment> findLockedById(@Param("id") String id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Payment p where p.providerLinkId = :providerLinkId")
    Optional<Payment> findLockedByProviderLinkId(@Param("providerLinkId") String providerLinkId);

    List<Payment> findTop20ByStatusOrderByCreatedAtAsc(PaymentStatus status);
}
