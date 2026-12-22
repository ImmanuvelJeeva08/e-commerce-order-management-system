package com.example.e_commerce_order_management_system.repository;

import com.example.e_commerce_order_management_system.entity.User;
import com.example.e_commerce_order_management_system.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserRepository extends JpaRepository<User, String> {

    Optional<User> findByUuid(String uuid);

    Optional<User> findByEmail(String email);

    boolean existsByRole(Role role);
}