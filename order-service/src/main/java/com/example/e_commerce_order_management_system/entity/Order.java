package com.example.e_commerce_order_management_system.entity;

import com.example.e_commerce_order_management_system.enums.OrderStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(
        name = "orders",
        uniqueConstraints = {
                @UniqueConstraint(
                        name = "uk_orders_customer_idempotency",
                        columnNames = {"customer_id", "idempotency_key"}
                )
        }
)
@EntityListeners(AuditingEntityListener.class)
@Setter
@Getter
public class Order {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String uuid;

    @ManyToOne
    @JoinColumn(name = "customer_id")
    Customer customer;

    @OneToMany(
            mappedBy = "order",
            fetch = FetchType.LAZY,
            cascade = CascadeType.ALL
    )
    List<OrderItem> orderItems = new ArrayList<>();

    @Enumerated(EnumType.STRING)
    OrderStatus orderStatus;

    private BigDecimal totalAmount;

    @Version
    Long version;

    @Column(name = "payment_id")
    String paymentId;

    @Column(name = "provider_payment_id")
    String providerPaymentId;

    @Column(name = "idempotency_key", length = 100)
    private String idempotencyKey;

    @Column(name = "request_hash", length = 64)
    private String requestHash;

    @CreatedDate
    LocalDateTime dateCreated;

    @LastModifiedDate
    LocalDateTime dateModified;

    public void markPaid(
            String paymentId,
            String providerPaymentId,
            LocalDateTime paidAt) {

        this.orderStatus = OrderStatus.PAID;
        this.paymentId = paymentId;
        this.providerPaymentId = providerPaymentId;
        this.dateModified = paidAt;
    }
}
