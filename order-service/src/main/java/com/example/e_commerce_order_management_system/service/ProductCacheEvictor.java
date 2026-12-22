package com.example.e_commerce_order_management_system.service;

import com.example.e_commerce_order_management_system.utils.AfterCommit;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.cache.Cache;
import org.springframework.cache.CacheManager;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.List;

/**
 * GET /api/product/get/{id} is cached in Redis, and that response includes stockAvailable. Every order,
 * cancellation or failed payment changes stock, so the cached entry must be dropped, otherwise customers
 * keep seeing "in stock" for up to the cache TTL. Eviction waits for the commit so a concurrent reader
 * cannot re-cache the old value.
 */
@Component
@RequiredArgsConstructor
public class ProductCacheEvictor {

    private static final Logger log = LoggerFactory.getLogger(ProductCacheEvictor.class);
    private static final String CACHE = "products";

    private final CacheManager cacheManager;

    public void evictAfterCommit(Collection<String> productIds) {
        List<String> ids = List.copyOf(productIds);
        AfterCommit.run(() -> {
            try {
                Cache cache = cacheManager.getCache(CACHE);
                if (cache != null) {
                    ids.forEach(cache::evict);
                }
            } catch (RuntimeException e) {
                log.warn("Could not evict product cache entries {}: {}", ids, e.getMessage());
            }
        });
    }
}
