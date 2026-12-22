package com.example.e_commerce_order_management_system.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@EntityListeners(AuditingEntityListener.class)
@Getter
@Setter
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String uuid;

    String name;
    BigDecimal price;
    BigDecimal stockAvailable;

    /** Soft delete: old orders keep pointing at the product row, the catalogue just stops showing it. */
    @Column(nullable = false, columnDefinition = "boolean default false")
    boolean deleted = false;

    /** File name inside the image storage (see ProductImageStorage); null when the product has no image. */
    @Column(length = 120)
    String imageFileName;

    @Column(length = 40)
    String imageContentType;

    @CreatedDate
    LocalDateTime dateCreated;

    @LastModifiedDate
    LocalDateTime dateModified;

}
