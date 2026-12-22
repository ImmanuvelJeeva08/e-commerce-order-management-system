package com.example.e_commerce_order_management_system.service;

import com.example.e_commerce_order_management_system.requestDTO.UserRequest;
import com.example.e_commerce_order_management_system.responseDTO.APIResponse;
import com.example.e_commerce_order_management_system.responseDTO.CustomerDetails;
import com.example.e_commerce_order_management_system.responseDTO.UserResponse;
import org.springframework.http.ResponseEntity;

import java.util.List;

public interface AdminService {

    public ResponseEntity<APIResponse<UserResponse>> createAdmin(UserRequest userRequest);

    public ResponseEntity<APIResponse<UserResponse>> getAdmin(String uuid);

    public ResponseEntity<APIResponse<List<UserResponse>>> getAllCustomer();

}
