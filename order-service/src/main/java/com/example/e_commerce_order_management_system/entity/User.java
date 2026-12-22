package com.example.e_commerce_order_management_system.entity;

import com.example.e_commerce_order_management_system.enums.Role;
import com.example.e_commerce_order_management_system.utils.FieldValidation;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import lombok.Getter;
import lombok.Setter;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@EntityListeners(AuditingEntityListener.class)
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    String uuid;

    @NotBlank(message = FieldValidation.NAME)
    String name;

    @Column(unique = true)
    String email;

    @Column(unique = true)
    String mobileNumber;

    @Enumerated(EnumType.STRING)
    Role role;

    String password;

    @CreatedDate
    LocalDateTime dateCreated;

    @LastModifiedDate
    LocalDateTime dateModified;
}
