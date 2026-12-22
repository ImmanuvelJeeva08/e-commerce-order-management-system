package com.example.e_commerce_order_management_system.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import com.example.e_commerce_order_management_system.exception.ProductNotFoundException;
import com.example.e_commerce_order_management_system.repository.InventoryRepository;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;

@Service
public class RedisInventoryReservationService {

    private static final Logger log =
            LoggerFactory.getLogger(RedisInventoryReservationService.class);

    private final StringRedisTemplate redisTemplate;
    private final InventoryRepository inventoryRepository;
    private final DefaultRedisScript<Long> reserveScript;
    private final DefaultRedisScript<Long> commitScript;
    private final DefaultRedisScript<Long> releaseScript;

    public RedisInventoryReservationService(
            StringRedisTemplate redisTemplate,
            InventoryRepository inventoryRepository,
            @Qualifier("reserveStockScript") DefaultRedisScript<Long> reserveScript,
            @Qualifier("commitStockScript") DefaultRedisScript<Long> commitScript,
            @Qualifier("releaseStockScript") DefaultRedisScript<Long> releaseScript) {

        this.redisTemplate = redisTemplate;
        this.inventoryRepository = inventoryRepository;
        this.reserveScript = reserveScript;
        this.commitScript = commitScript;
        this.releaseScript = releaseScript;
    }

    public enum ReserveResult {
        RESERVED,
        ALREADY_RESERVED,
        INSUFFICIENT_STOCK
    }

    /**
     * Atomically reserves units in Redis. The MySQL transaction remains the
     * durable source of truth and performs a second stock check before commit.
     */
    public ReserveResult reserve(
            String productId,
            String reservationId,
            int quantity) {

        List<String> keys = List.of(
                stockKey(productId),
                reservationKey(productId, reservationId),
                epochKey(productId)
        );

        // Fast path: if Redis already has a stock counter and epoch, no MySQL
        // stock read is performed for this checkout.
        Long result = executeReserveScript(keys, quantity, "");

        if (result != null && result == -1L) {
            // Cold/missing Redis counter: load the durable value once, then race
            // safely to initialize it through the same atomic Lua script.
            BigDecimal mysqlStock = inventoryRepository.findStockAvailableByUuid(productId)
                    .orElseThrow(() -> new ProductNotFoundException("Product not found"));

            long initialStock = toWholeUnits(mysqlStock, "MySQL stock");

            result = executeReserveScript(
                    keys,
                    quantity,
                    String.valueOf(initialStock)
            );
        }

        if (result == null) {
            throw new IllegalStateException("Redis stock reservation returned null");
        }

        return switch (result.intValue()) {
            case 1 -> ReserveResult.RESERVED;
            case 2 -> ReserveResult.ALREADY_RESERVED;
            case 0 -> ReserveResult.INSUFFICIENT_STOCK;
            case -2 -> throw new IllegalArgumentException(
                    "Idempotency key was reused with a different product quantity");
            case -3 -> throw new IllegalArgumentException(
                    "Reservation quantity must be a positive whole number");
            case -4 -> throw new IllegalStateException(
                    "This reservation was already committed but no matching order was found");
            case -5 -> throw new IllegalStateException(
                    "Redis stock counter or reservation data is invalid");
            default -> throw new IllegalStateException(
                    "Invalid Redis reservation result: " + result);
        };
    }

    private Long executeReserveScript(
            List<String> keys,
            int quantity,
            String initialStock) {

        return redisTemplate.execute(
                reserveScript,
                keys,
                String.valueOf(quantity),
                initialStock,
                UUID.randomUUID().toString()
        );
    }

    /**
     * Marks the Redis reservation as committed after MySQL records payment success.
     * This does not decrement stock again; stock was reserved during checkout.
     */
    public void commit(String productId, String reservationId, int quantity) {

        Long result = redisTemplate.execute(
                commitScript,
                List.of(reservationKey(productId, reservationId)),
                String.valueOf(quantity)
        );

        if (result == null || (result != 1 && result != 2 && result != 3)) {
            throw new IllegalStateException(
                    "Unable to commit Redis inventory reservation: " + result);
        }
    }

    /**
     * Releases stock after MySQL has restored it. If Redis lost the reservation
     * metadata, the script invalidates the stock counter so it is lazily rebuilt
     * from MySQL instead of risking a duplicate increment.
     */
    public void release(
            String productId,
            String reservationId,
            int quantity) {

        Long result = redisTemplate.execute(
                releaseScript,
                List.of(
                        stockKey(productId),
                        reservationKey(productId, reservationId),
                        epochKey(productId)
                ),
                String.valueOf(quantity)
        );

        if (result == null || (result != 1 && result != 2 && result != 3)) {
            throw new IllegalStateException(
                    "Unable to release Redis inventory reservation: " + result);
        }

        if (result == 3) {
            log.warn(
                    "Redis reservation metadata was missing for productId={}; stock counter and epoch were invalidated for MySQL reinitialization",
                    productId
            );
        }
    }

    /**
     * Product stock can be edited by an administrator. Delete the Redis counter
     * after the MySQL transaction commits so the next reservation reloads it.
     */
    public void evictStockKey(String productId) {
        redisTemplate.delete(List.of(stockKey(productId), epochKey(productId)));
    }

    public static String reservationId(
            String customerId,
            String idempotencyKey,
            String productId) {

        String value = customerId + "|" + idempotencyKey + "|" + productId;

        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is not available", ex);
        }
    }

    private long toWholeUnits(BigDecimal value, String fieldName) {
        if (value == null || value.signum() < 0) {
            throw new IllegalArgumentException(fieldName + " must be zero or greater");
        }

        try {
            return value.longValueExact();
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(
                    fieldName + " must contain whole units because order quantities are integers",
                    ex
            );
        }
    }

    private String stockKey(String productId) {
        return "inventory:stock:{" + productId + "}";
    }

    private String reservationKey(String productId, String reservationId) {
        return "inventory:reservation:{" + productId + "}:" + reservationId;
    }

    private String epochKey(String productId) {
        return "inventory:epoch:{" + productId + "}";
    }
}
