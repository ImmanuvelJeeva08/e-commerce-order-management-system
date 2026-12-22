package com.example.aicustomersupportservice.service;

import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.util.List;

@Component
public class OrderSelectionStore {
    private static final Duration TTL = Duration.ofMinutes(30);
    private static final String KEY_PREFIX = "shopwave:ai:order-selection:";
    private static final TypeReference<List<String>> ORDER_ID_LIST = new TypeReference<>() { };

    private final StringRedisTemplate redis;
    private final ObjectMapper objectMapper;

    public OrderSelectionStore(StringRedisTemplate redis, ObjectMapper objectMapper) {
        this.redis = redis;
        this.objectMapper = objectMapper;
    }

    public void replace(String authenticatedSubject, String conversationId, List<String> orderIds) {
        try {

            redis.opsForValue().set(
                    key(authenticatedSubject, conversationId),
                    objectMapper.writeValueAsString(orderIds),
                    TTL
            );
        } catch (Exception ex) {
            throw new IllegalStateException("Could not save the current order selection.", ex);
        }
    }

    public void clear(String authenticatedSubject, String conversationId) {
        redis.delete(key(authenticatedSubject, conversationId));
    }

    public String resolve(String authenticatedSubject, String conversationId, int serialNumber) {
        String key = key(authenticatedSubject, conversationId);
        String json = redis.opsForValue().get(key);
        if (json == null) return null;

        try {
            List<String> orderIds = objectMapper.readValue(json, ORDER_ID_LIST);
            if (serialNumber < 1 || serialNumber > orderIds.size()) return null;
            redis.expire(key, TTL);
            return orderIds.get(serialNumber - 1);
        } catch (Exception ex) {
            redis.delete(key);
            return null;
        }
    }

    private String key(String subject, String conversationId) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(
                    (subject + ":" + conversationId).getBytes(StandardCharsets.UTF_8));
            return KEY_PREFIX + java.util.HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 is unavailable.", ex);
        }
    }
}
