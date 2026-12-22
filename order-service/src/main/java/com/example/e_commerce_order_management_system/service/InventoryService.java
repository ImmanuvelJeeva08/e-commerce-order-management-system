package com.example.e_commerce_order_management_system.service;

import com.example.e_commerce_order_management_system.requestDTO.ProductRequest;
import com.example.e_commerce_order_management_system.responseDTO.APIResponse;
import com.example.e_commerce_order_management_system.responseDTO.ProductResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

public interface InventoryService {
    ProductResponse createProduct(ProductRequest productRequest);

    ProductResponse getProduct(String uuid);

    Page<ProductResponse> getProducts(String query, Pageable pageable);

    ProductResponse updateProduct(ProductRequest productRequest);

    void deleteProduct(String uuid);

}
