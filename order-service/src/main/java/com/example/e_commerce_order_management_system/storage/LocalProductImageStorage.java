package com.example.e_commerce_order_management_system.storage;

import com.example.e_commerce_order_management_system.exception.ProductNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.util.UUID;

/** Stores images on the local disk under app.storage.product-images-dir. Good for development and single-node deployments. */
@Component
public class LocalProductImageStorage implements ProductImageStorage {

    private static final Logger log = LoggerFactory.getLogger(LocalProductImageStorage.class);

    private final Path root;

    public LocalProductImageStorage(@Value("${app.storage.product-images-dir:./uploads/product-images}") String directory) {
        this.root = Paths.get(directory).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create image directory " + root, e);
        }
    }

    @Override
    public String save(byte[] data, String extension) {
        // The name is generated here, never taken from the upload, so a client cannot choose where a file goes.
        String fileName = UUID.randomUUID() + "." + extension;
        try {
            Files.write(resolve(fileName), data, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not store the image", e);
        }
        return fileName;
    }

    @Override
    public Resource load(String fileName) {
        Path file = resolve(fileName);
        if (!Files.isReadable(file)) {
            throw new ProductNotFoundException("Image file not found");
        }
        return new FileSystemResource(file);
    }

    @Override
    public void delete(String fileName) {
        try {
            Files.deleteIfExists(resolve(fileName));
        } catch (IOException | RuntimeException e) {
            log.warn("Could not delete image file {}: {}", fileName, e.getMessage());
        }
    }

    /** Resolves a stored name and refuses anything that would escape the image directory. */
    private Path resolve(String fileName) {
        Path file = root.resolve(fileName).normalize();
        if (!file.startsWith(root)) {
            throw new IllegalArgumentException("Invalid image file name");
        }
        return file;
    }
}
