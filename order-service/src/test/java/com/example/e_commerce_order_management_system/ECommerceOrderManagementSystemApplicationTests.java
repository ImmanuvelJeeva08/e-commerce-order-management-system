package com.example.e_commerce_order_management_system;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {"security.jwt.secret=test-only-signing-secret-that-is-long-enough-for-hmac-sha256", "spring.datasource.password=test-only-password"})
class ECommerceOrderManagementSystemApplicationTests {

    @Test
    void contextLoads() {
    }

}
