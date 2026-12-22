package com.example.e_commerce_order_management_system.service;

import com.example.e_commerce_order_management_system.config.SecurityConfigForStatelessAuthentication;
import com.example.e_commerce_order_management_system.entity.Customer;
import com.example.e_commerce_order_management_system.entity.User;
import com.example.e_commerce_order_management_system.enums.Role;
import com.example.e_commerce_order_management_system.exception.UserNotFoundException;
import com.example.e_commerce_order_management_system.repository.CustomerRepository;
import com.example.e_commerce_order_management_system.repository.UserRepository;
import com.example.e_commerce_order_management_system.requestDTO.UserRequest;
import com.example.e_commerce_order_management_system.responseDTO.APIResponse;
import com.example.e_commerce_order_management_system.responseDTO.UserResponse;
import com.example.e_commerce_order_management_system.utils.CopyFields;
import com.example.e_commerce_order_management_system.utils.MessageConstants;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminServiceImpl implements AdminService{

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;

    @Override
    public ResponseEntity<APIResponse<UserResponse>> createAdmin(UserRequest userRequest) {
        User user = new User();
        BeanUtils.copyProperties(userRequest, user);
        user.setPassword(SecurityConfigForStatelessAuthentication.passwordEncoder().encode(user.getPassword()));
        user.setRole(Role.ADMIN);
        userRepository.save(user);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new APIResponse<>(MessageConstants.SUCCESSFULLY_CREATED, CopyFields.createUserResponse(user)));
    }

    @Override
    public ResponseEntity<APIResponse<UserResponse>> getAdmin(String uuid) {
        User user = userRepository.findByUuid(uuid)
                .orElseThrow(() -> new UserNotFoundException(MessageConstants.USER_NOT_FOUND));
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new APIResponse<>(MessageConstants.SUCCESSFULLY_OBTAINED, CopyFields.createUserResponse(user)));
    }

    @Override
    public ResponseEntity<APIResponse<List<UserResponse>>> getAllCustomer(){
        List<Customer> customerList = customerRepository.findAll();
        List<UserResponse> customers = customerList.stream().map(CopyFields::createCustomerResponse).toList();
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new APIResponse<>(MessageConstants.SUCCESSFULLY_OBTAINED, customers));
    }

}
