package com.example.e_commerce_order_management_system.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Configuration
public class JWTConfig {
    @Bean
    public SecretKey secretKey(@Value("${security.jwt.secret}") String secret) {
        if (secret == null || secret.length() < 32) throw new IllegalStateException("JWT_SECRET must contain at least 32 characters");
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }
    @Bean public JwtEncoder jwtEncoder(SecretKey secretKey) { return NimbusJwtEncoder.withSecretKey(secretKey).build(); }
    @Bean public JwtDecoder jwtDecoder(SecretKey secretKey) { return NimbusJwtDecoder.withSecretKey(secretKey).build(); }
}
