package com.example.e_commerce_order_management_system.service;

import com.example.e_commerce_order_management_system.entity.Product;
import com.example.e_commerce_order_management_system.exception.InvalidImageException;
import com.example.e_commerce_order_management_system.exception.ProductNotFoundException;
import com.example.e_commerce_order_management_system.repository.InventoryRepository;
import com.example.e_commerce_order_management_system.responseDTO.ProductResponse;
import com.example.e_commerce_order_management_system.storage.ProductImageStorage;
import com.example.e_commerce_order_management_system.utils.AfterCommit;
import com.example.e_commerce_order_management_system.utils.CopyFields;
import com.example.e_commerce_order_management_system.utils.ImageTypeDetector;
import com.example.e_commerce_order_management_system.utils.ImageTypeDetector.ImageType;
import com.example.e_commerce_order_management_system.utils.MessageConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CachePut;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.UncheckedIOException;

/** Upload, replace, remove and read the single image of a product. */
@Service
@RequiredArgsConstructor
public class ProductImageService {

    public static final long MAX_BYTES = 5L * 1024 * 1024;

    private final InventoryRepository inventoryRepository;
    private final ProductImageStorage storage;

    public record StoredImage(Resource resource, String contentType) { }

    @Transactional
    @CachePut(value = "products", key = "#uuid")
    public ProductResponse upload(String uuid, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new InvalidImageException("Choose an image file to upload.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new InvalidImageException("The image must be 5 MB or smaller.");
        }
        byte[] data;
        try {
            data = file.getBytes();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not read the uploaded file", e);
        }
        ImageType type = ImageTypeDetector.detect(data)
                .orElseThrow(() -> new InvalidImageException("Only JPEG, PNG or WebP images are allowed."));

        Product product = findActive(uuid);
        String previous = product.getImageFileName();

        String stored = storage.save(data, type.extension());
        AfterCommit.onRollback(() -> storage.delete(stored));       // do not leave an orphan if the DB write fails

        product.setImageFileName(stored);
        product.setImageContentType(type.contentType());
        inventoryRepository.save(product);

        if (previous != null) {
            AfterCommit.run(() -> storage.delete(previous));         // the replaced image goes away after commit
        }
        return CopyFields.response(product);
    }

    @Transactional
    @CachePut(value = "products", key = "#uuid")
    public ProductResponse remove(String uuid) {
        Product product = findActive(uuid);
        String previous = product.getImageFileName();
        product.setImageFileName(null);
        product.setImageContentType(null);
        inventoryRepository.save(product);
        if (previous != null) {
            AfterCommit.run(() -> storage.delete(previous));
        }
        return CopyFields.response(product);
    }

    @Transactional(readOnly = true)
    public StoredImage load(String uuid) {
        Product product = findActive(uuid);
        if (product.getImageFileName() == null) {
            throw new ProductNotFoundException("This product has no image");
        }
        return new StoredImage(storage.load(product.getImageFileName()), product.getImageContentType());
    }

    private Product findActive(String uuid) {
        return inventoryRepository.findById(uuid)
                .filter(p -> !p.isDeleted())
                .orElseThrow(() -> new ProductNotFoundException(MessageConstants.PRODUCT_NOT_FOUND));
    }
}
