package com.example.e_commerce_order_management_system.storage;

import org.springframework.core.io.Resource;

/**
 * Where product image bytes live. The database only stores the returned file name, so moving from local disk
 * to S3 / Azure Blob / GCS means adding one more implementation of this interface; nothing else changes.
 */
public interface ProductImageStorage {

    /** Stores the bytes under a freshly generated name and returns that name. */
    String save(byte[] data, String extension);

    /** Throws ProductNotFoundException if the file no longer exists. */
    Resource load(String fileName);

    /** Best effort; missing files are ignored. */
    void delete(String fileName);
}
