package com.example.e_commerce_order_management_system.responseDTO;

import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public record ProductResponse(
        String uuid,
        String name,
        BigDecimal price,
        BigDecimal stockAvailable,
        LocalDateTime dateCreated,
        LocalDateTime dateModified,
        String imageUrl
) implements Serializable { }
