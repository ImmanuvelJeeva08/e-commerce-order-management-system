package com.example.e_commerce_order_management_system;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest(properties = {
        "security.jwt.secret=test-only-signing-secret-that-is-long-enough-for-hmac-sha256"
})
@ActiveProfiles("test")
class ECommerceOrderManagementSystemApplicationTests {

    @Test
    void contextLoads() {
    }

}