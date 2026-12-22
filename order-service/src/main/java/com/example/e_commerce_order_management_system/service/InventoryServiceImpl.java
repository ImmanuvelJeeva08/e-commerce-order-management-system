package com.example.e_commerce_order_management_system.service;

import com.example.e_commerce_order_management_system.entity.Product;
import com.example.e_commerce_order_management_system.exception.ProductNotFoundException;
import com.example.e_commerce_order_management_system.repository.InventoryRepository;
import com.example.e_commerce_order_management_system.requestDTO.ProductRequest;
import com.example.e_commerce_order_management_system.responseDTO.ProductResponse;
import com.example.e_commerce_order_management_system.storage.ProductImageStorage;
import com.example.e_commerce_order_management_system.utils.AfterCommit;
import com.example.e_commerce_order_management_system.utils.CopyFields;
import com.example.e_commerce_order_management_system.utils.MessageConstants;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

@Service
@RequiredArgsConstructor
public class InventoryServiceImpl implements InventoryService {

    private final InventoryRepository inventoryRepository;
    private final ProductImageStorage imageStorage;
    private final RedisInventoryReservationService redisInventoryReservationService;

    @Transactional
    public ProductResponse createProduct(ProductRequest productRequest){
        validateWholeNumberStock(productRequest.stockAvailable());
        Product product = new Product();
        BeanUtils.copyProperties(productRequest, product);
        inventoryRepository.save(product);
        return CopyFields.response(product);
    }

    @Override
    @Transactional(readOnly = true)
    public Page<ProductResponse> getProducts(String query, Pageable pageable) {
        String term = query == null ? "" : query.trim();
        Page<ProductResponse> productResponses = inventoryRepository.findByDeletedFalseAndNameContainingIgnoreCase(term, pageable)
                .map(CopyFields::response);
        System.out.println(productResponses.getTotalElements());
        return productResponses;
    }

    @Cacheable(value = "products", key = "#uuid")
    @Retry(name = "getProduct", fallbackMethod = "defaultResponse")
    public ProductResponse getProduct(String uuid){
        Product product = inventoryRepository.findById(uuid)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ProductNotFoundException(MessageConstants.PRODUCT_NOT_FOUND));

        return CopyFields.response(product);
    }

    @Override
    @Transactional
    @CacheEvict(value = "products", key = "#uuid")
    public void deleteProduct(String uuid) {
        Product product = inventoryRepository.findById(uuid)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ProductNotFoundException(MessageConstants.PRODUCT_NOT_FOUND));
        String image = product.getImageFileName();
        product.setDeleted(true);
        product.setImageFileName(null);
        product.setImageContentType(null);
        inventoryRepository.save(product);
        if (image != null) {
            AfterCommit.run(() -> imageStorage.delete(image));
        }
        AfterCommit.run(() -> redisInventoryReservationService.evictStockKey(uuid));
    }

    public void defaultResponse(){
        //retun default response
    }

    @Transactional
    @CachePut(value = "products", key = "#productRequest.uuid")
    public ProductResponse updateProduct(ProductRequest productRequest) {
        validateWholeNumberStock(productRequest.stockAvailable());

        Product product = inventoryRepository.findByUuidForUpdate(productRequest.uuid())
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ProductNotFoundException(MessageConstants.PRODUCT_NOT_FOUND));

        String[] ignoreFields = { "uuid", "dateCreated", "dateModified" };
        BeanUtils.copyProperties(productRequest, product, ignoreFields);
        inventoryRepository.save(product);

        // Rebuild the Redis stock counter from committed MySQL stock.
        AfterCommit.run(() -> redisInventoryReservationService.evictStockKey(product.getUuid()));

        return CopyFields.response(product);
    }

    @Transactional
    public synchronized void m(String p1){
        System.out.println("Lock Accquired for " +p1);
            String uuid = "80dcec51-20b5-4a4c-8e4d-72096e7e8958";
            Product product = inventoryRepository.findById(uuid).orElseThrow(() ->
                    new ProductNotFoundException(MessageConstants.PRODUCT_NOT_FOUND));
            System.out.println(product.getPrice());

            product.setUuid(uuid);
            product.setName(p1);
            product.setPrice(product.getPrice().add(new BigDecimal(1000)));
            product.setStockAvailable(product.getStockAvailable().add(new BigDecimal(100)));
            inventoryRepository.save(product);
            AfterCommit.run(() -> redisInventoryReservationService.evictStockKey(uuid));
        System.out.println("Lock released");
//        BigDecimal price = new BigDecimal(1000);
//        BigDecimal stock = new BigDecimal(100);
//
//        inventoryRepository.updateProduct(uuid, price, stock); //atomic SQL Update
    }

    private void validateWholeNumberStock(BigDecimal stock) {
        if (stock == null || stock.signum() < 0) {
            throw new IllegalArgumentException("Stock cannot be negative");
        }

        try {
            stock.longValueExact();
        } catch (ArithmeticException ex) {
            throw new IllegalArgumentException(
                    "Stock must be a whole number because checkout quantities are integers",
                    ex
            );
        }
    }
}
