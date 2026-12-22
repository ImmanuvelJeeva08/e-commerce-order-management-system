package com.example.e_commerce_order_management_system.controller;

import com.example.e_commerce_order_management_system.requestDTO.ProductRequest;
import com.example.e_commerce_order_management_system.responseDTO.APIResponse;
import com.example.e_commerce_order_management_system.responseDTO.ProductResponse;
import com.example.e_commerce_order_management_system.service.InventoryService;
import com.example.e_commerce_order_management_system.service.ProductImageService;
import com.example.e_commerce_order_management_system.service.ProductImageService.StoredImage;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.Resource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.time.Duration;
import java.util.Set;

@RestController
@RequestMapping("/api/product")
@RequiredArgsConstructor
public class InventoryController {

    /** Only these fields may be used in ?sort=field,asc|desc (anything else falls back to newest first). */
    private static final Set<String> SORTABLE = Set.of("name", "price", "dateCreated", "dateModified");

    private final InventoryService inventoryService;
    private final ProductImageService productImageService;

    @PostMapping("/create")
    public ResponseEntity<APIResponse<ProductResponse>> createProduct(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new APIResponse<>("Product created successfully", inventoryService.createProduct(request)));
    }

    /** Public catalogue. Optional: ?q=text (name contains), ?sort=price,asc, ?page=0&size=12 */
    @GetMapping
    public ResponseEntity<APIResponse<Page<ProductResponse>>> getProducts(
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "12") int size,
            @RequestParam(required = false) String sort) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100), parseSort(sort));
        return ResponseEntity.ok(new APIResponse<>("Products retrieved successfully",
                inventoryService.getProducts(q, pageable)));
    }

    @GetMapping("/get/{uuid}")
    public ResponseEntity<APIResponse<ProductResponse>> getProductInfo(@PathVariable String uuid) {
        return ResponseEntity.ok(new APIResponse<>("Product retrieved successfully", inventoryService.getProduct(uuid)));
    }

    @PutMapping("/update")
    public ResponseEntity<APIResponse<ProductResponse>> updateProduct(@Valid @RequestBody ProductRequest request) {
        return ResponseEntity.ok(new APIResponse<>("Product updated successfully", inventoryService.updateProduct(request)));
    }

    /** Soft delete (ADMIN). Past orders keep their product; the catalogue and checkout stop seeing it. */
    @DeleteMapping("/delete/{uuid}")
    public ResponseEntity<APIResponse<Void>> deleteProduct(@PathVariable String uuid) {
        inventoryService.deleteProduct(uuid);
        return ResponseEntity.ok(new APIResponse<>("Product deleted successfully", null));
    }

    // ---------------------------------------------------------------- product image

    /** Upload or replace the product image (ADMIN). multipart/form-data, field name "file". JPEG, PNG or WebP, max 5 MB. */
    @PostMapping(value = "/{uuid}/image", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<APIResponse<ProductResponse>> uploadImage(@PathVariable String uuid,
                                                                    @RequestPart("file") MultipartFile file) {
        return ResponseEntity.ok(new APIResponse<>("Product image saved", productImageService.upload(uuid, file)));
    }

    /** Public: the browser loads this directly from an <img> tag, so it cannot require a bearer token. */
    @GetMapping("/{uuid}/image")
    public ResponseEntity<Resource> getImage(@PathVariable String uuid) {
        StoredImage image = productImageService.load(uuid);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(image.contentType()))
                .cacheControl(CacheControl.maxAge(Duration.ofDays(365)).cachePublic().immutable())  // URL carries ?v=, so it is safe
                .header("X-Content-Type-Options", "nosniff")
                .body(image.resource());
    }

    @DeleteMapping("/{uuid}/image")
    public ResponseEntity<APIResponse<ProductResponse>> deleteImage(@PathVariable String uuid) {
        return ResponseEntity.ok(new APIResponse<>("Product image removed", productImageService.remove(uuid)));
    }

    private static Sort parseSort(String sort) {
        if (sort != null) {
            String[] parts = sort.split(",");
            if (SORTABLE.contains(parts[0])) {
                Sort.Direction direction = parts.length > 1 && "asc".equalsIgnoreCase(parts[1])
                        ? Sort.Direction.ASC : Sort.Direction.DESC;
                return Sort.by(direction, parts[0]);
            }
        }
        return Sort.by(Sort.Direction.DESC, "dateCreated");
    }
}
