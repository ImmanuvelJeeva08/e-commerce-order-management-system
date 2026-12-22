package com.example.e_commerce_order_management_system.config;

import com.example.e_commerce_order_management_system.entity.User;
import com.example.e_commerce_order_management_system.enums.Role;
import com.example.e_commerce_order_management_system.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class AdminInitializer implements CommandLineRunner {
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    @Value("${bootstrap.admin.name:}") private String name;
    @Value("${bootstrap.admin.email:}") private String email;
    @Value("${bootstrap.admin.mobile:}") private String mobile;
    @Value("${bootstrap.admin.password:}") private String password;

    @Override
    public void run(String... args) {
        if (userRepository.existsByRole(Role.ADMIN)) return;
        if (name.isBlank() || email.isBlank() || mobile.isBlank() || password.length() < 12) {
            System.out.println("No ADMIN account exists. Set BOOTSTRAP_ADMIN_* environment variables once to create the first admin.");
            return;
        }
        User admin = new User();
        admin.setName(name);
        admin.setEmail(email);
        admin.setMobileNumber(mobile);
        admin.setPassword(passwordEncoder.encode(password));
        admin.setRole(Role.ADMIN);
        userRepository.save(admin);
        System.out.println("Initial ADMIN account created from bootstrap environment variables.");
    }
}
