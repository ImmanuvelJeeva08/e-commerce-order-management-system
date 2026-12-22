package com.example.e_commerce_order_management_system.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Table(name = "addresses")
@Getter
@Setter
@EntityListeners(AuditingEntityListener.class)
public class Address {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String uuid;

    @NotBlank
    String addressLine1;

    String addressLine2;

    @NotBlank
    String city;

    @NotBlank
    String state;

    @NotBlank
    String country;

    @NotBlank
    String postalCode;

    boolean defaultAddress;

    @ManyToOne
    @JoinColumn(name = "customer_id")
    Customer customer;

    @CreatedDate
    LocalDateTime dateCreated;

    @LastModifiedDate
    LocalDateTime dateModified;
}
