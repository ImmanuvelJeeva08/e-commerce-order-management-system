package com.example.e_commerce_order_management_system.controller;

import com.example.e_commerce_order_management_system.requestDTO.UserRequest;
import com.example.e_commerce_order_management_system.responseDTO.APIResponse;
import com.example.e_commerce_order_management_system.responseDTO.UserResponse;
import com.example.e_commerce_order_management_system.service.AdminService;
import com.example.e_commerce_order_management_system.service.UserService;
import com.example.e_commerce_order_management_system.utils.MessageConstants;
import com.example.e_commerce_order_management_system.repository.OrderRepository;
import com.example.e_commerce_order_management_system.repository.InventoryRepository;
import com.example.e_commerce_order_management_system.entity.Order;
import com.example.e_commerce_order_management_system.enums.OrderStatus;
import com.example.e_commerce_order_management_system.responseDTO.AdminOrderResponse;
import com.example.e_commerce_order_management_system.responseDTO.AdminDashboardResponse;
import com.example.e_commerce_order_management_system.utils.CopyFields;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/admin")
@RequiredArgsConstructor
public class AdminController {

    private final AdminService adminService;
    private final UserService userService;
    private final OrderRepository orderRepository;
    private final InventoryRepository inventoryRepository;

    @GetMapping("/orders")
    @Transactional(readOnly = true)
    public ResponseEntity<APIResponse<Page<AdminOrderResponse>>> getAllOrders(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(required = false) OrderStatus status) {
        Pageable pageable = PageRequest.of(Math.max(0, page), Math.min(Math.max(1, size), 100),
                Sort.by(Sort.Direction.DESC, "dateCreated"));
        Page<Order> orders = status == null
                ? orderRepository.findAll(pageable)
                : orderRepository.findByOrderStatus(status, pageable);
        Page<AdminOrderResponse> result = orders.map(this::toAdminOrder);
        return ResponseEntity.ok(new APIResponse<>("Orders retrieved successfully", result));
    }

    @GetMapping("/dashboard")
    @Transactional(readOnly = true)
    public ResponseEntity<APIResponse<AdminDashboardResponse>> dashboard() {
        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (OrderStatus s : OrderStatus.values()) {
            byStatus.put(s.name(), 0L);
        }
        for (Object[] row : orderRepository.countGroupedByStatus()) {
            byStatus.put(((OrderStatus) row[0]).name(), (Long) row[1]);
        }
        AdminDashboardResponse response = new AdminDashboardResponse(
                orderRepository.count(),
                byStatus.get(OrderStatus.PENDING_PAYMENT.name()),
                inventoryRepository.countByDeletedFalse(),
                java.util.Optional.ofNullable(orderRepository.sumTotalAmountByOrderStatus(OrderStatus.PAID)).orElse(BigDecimal.ZERO),
                inventoryRepository.countByDeletedFalseAndStockAvailableLessThanEqual(BigDecimal.valueOf(5)),
                byStatus);
        return ResponseEntity.ok(new APIResponse<>("Dashboard summary retrieved successfully", response));
    }

    private AdminOrderResponse toAdminOrder(Order order) {
        var mapped = CopyFields.mapToResponse(order);
        var customerUser = order.getCustomer().getUser();
        return new AdminOrderResponse(mapped.orderId(), mapped.customerId(), customerUser.getName(),
                customerUser.getEmail(), mapped.orderStatus(), mapped.items(), mapped.totalAmount(), mapped.dateCreated());
    }

    @PostMapping("/create")
    public ResponseEntity<APIResponse<UserResponse>> createAdmin(@RequestBody UserRequest userRequest){
        return adminService.createAdmin(userRequest);
    }

    @GetMapping("/get/{uuid}")
    public ResponseEntity<APIResponse<UserResponse>> getAdmin(@PathVariable String uuid){
        return adminService.getAdmin(uuid);
    }

    @PutMapping("/update")
    public ResponseEntity<APIResponse<UserResponse>> updateAdmin(@RequestBody UserRequest userRequest){
        UserResponse userResponse = userService.updateUser(userRequest);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new APIResponse<>(MessageConstants.SUCCESSFULLY_UPDATED, userResponse));

    }

    @GetMapping("/allCustomers")
    public ResponseEntity<APIResponse<List<UserResponse>>> getAllCustomers(){
        return adminService.getAllCustomer();
    }
}
