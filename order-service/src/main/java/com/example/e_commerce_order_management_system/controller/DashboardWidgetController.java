package com.example.e_commerce_order_management_system.controller;

import com.example.e_commerce_order_management_system.requestDTO.DashboardWidgetPreviewRequest;
import com.example.e_commerce_order_management_system.requestDTO.DashboardWidgetRequest;
import com.example.e_commerce_order_management_system.responseDTO.APIResponse;
import com.example.e_commerce_order_management_system.responseDTO.DashboardWidgetQueryResult;
import com.example.e_commerce_order_management_system.responseDTO.DashboardWidgetResponse;
import com.example.e_commerce_order_management_system.service.DashboardWidgetService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/admin/dashboard/widgets")
@RequiredArgsConstructor
public class DashboardWidgetController {

    private final DashboardWidgetService widgetService;

    @GetMapping
    public ResponseEntity<APIResponse<List<DashboardWidgetResponse>>> findAll() {
        return ResponseEntity.ok(new APIResponse<>("Dashboard widgets retrieved successfully", widgetService.findAll()));
    }

    @GetMapping("/active")
    public ResponseEntity<APIResponse<List<DashboardWidgetResponse>>> findActive() {
        return ResponseEntity.ok(new APIResponse<>("Active dashboard widgets retrieved successfully", widgetService.findActive()));
    }

    @PostMapping
    public ResponseEntity<APIResponse<DashboardWidgetResponse>> create(
            @Valid @RequestBody DashboardWidgetRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(new APIResponse<>("Dashboard widget created successfully", widgetService.create(request)));
    }

    @PutMapping("/{uuid}")
    public ResponseEntity<APIResponse<DashboardWidgetResponse>> update(
            @PathVariable String uuid,
            @Valid @RequestBody DashboardWidgetRequest request) {
        return ResponseEntity.ok(new APIResponse<>("Dashboard widget updated successfully", widgetService.update(uuid, request)));
    }

    @DeleteMapping("/{uuid}")
    public ResponseEntity<APIResponse<Void>> delete(@PathVariable String uuid) {
        widgetService.delete(uuid);
        return ResponseEntity.ok(new APIResponse<>("Dashboard widget deleted successfully", null));
    }

    @PostMapping("/preview")
    public ResponseEntity<APIResponse<DashboardWidgetQueryResult>> preview(
            @Valid @RequestBody DashboardWidgetPreviewRequest request) {
        return ResponseEntity.ok(new APIResponse<>("Query executed successfully", widgetService.preview(request.querySql())));
    }

    @GetMapping("/{uuid}/data")
    public ResponseEntity<APIResponse<DashboardWidgetQueryResult>> data(@PathVariable String uuid) {
        return ResponseEntity.ok(new APIResponse<>("Widget data retrieved successfully", widgetService.executeWidget(uuid)));
    }
}
