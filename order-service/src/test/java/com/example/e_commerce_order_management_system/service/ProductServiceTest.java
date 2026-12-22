package com.example.e_commerce_order_management_system.service;

import com.example.e_commerce_order_management_system.entity.Product;
import com.example.e_commerce_order_management_system.exception.ProductNotFoundException;
import com.example.e_commerce_order_management_system.repository.InventoryRepository;
import com.example.e_commerce_order_management_system.responseDTO.ProductResponse;
import com.example.e_commerce_order_management_system.utils.MessageConstants;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.junit.jupiter.api.Assertions.*;

import java.util.Optional;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.junit.jupiter.api.Assertions.assertThrows;

@ExtendWith(MockitoExtension.class)
public class ProductServiceTest {

    @Mock
    InventoryRepository inventoryRepository;

    @InjectMocks
    InventoryServiceImpl inventoryService;

    @Test
    void shouldReturnProductWhenExist(){
        String id = "750280be-b901-4f72-85f9-8ff81feb60a5";
        Product product = new Product();
        product.setUuid(id);
        product.setName("Laptop");

        when(inventoryRepository.findById(id))
                .thenReturn(Optional.of(product));

        ProductResponse result = inventoryService.getProduct(id);

        assertEquals("Laptop", result.name());

        verify(inventoryRepository).findById(id);
    }

    @Test
    void shouldNotReturnDeletedProduct() {
        String id = "11111111-1111-1111-1111-111111111111";
        Product product = new Product();
        product.setUuid(id);
        product.setName("Old Laptop");
        product.setDeleted(true);

        when(inventoryRepository.findById(id)).thenReturn(Optional.of(product));

        assertThrows(ProductNotFoundException.class, () -> inventoryService.getProduct(id));
    }
}
