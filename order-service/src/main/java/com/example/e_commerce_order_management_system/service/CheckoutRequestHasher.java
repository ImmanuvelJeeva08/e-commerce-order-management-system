package com.example.e_commerce_order_management_system.service;

import com.example.e_commerce_order_management_system.requestDTO.OrderRequest;
import org.springframework.stereotype.Component;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;
import java.util.Comparator;
import java.util.HexFormat;

@Component
public class CheckoutRequestHasher {

    public String hash(OrderRequest request) {

        try {
            MessageDigest digest =
                    MessageDigest.getInstance("SHA-256");

            StringBuilder content = new StringBuilder();

            content.append(request.customerId()).append("|");

            request.items().stream()
                    .sorted(Comparator.comparing(
                            item -> item.productId()
                    ))
                    .forEach(item -> content
                            .append(item.productId())
                            .append(":")
                            .append(item.quantity())
                            .append("|"));

            byte[] hash = digest.digest(
                    content.toString().getBytes(StandardCharsets.UTF_8)
            );

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(
                    "Unable to calculate checkout request hash", ex
            );
        }
    }
}
