package com.example.aicustomersupportservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "security.jwt.secret=test-only-signing-secret-that-is-long-enough-for-hmac-sha256")
class AiCustomerSupportServiceApplicationTests {

    @Test
    void contextLoads() {
    }

}
