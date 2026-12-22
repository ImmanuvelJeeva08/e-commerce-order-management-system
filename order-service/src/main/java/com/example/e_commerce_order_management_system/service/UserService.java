package com.example.e_commerce_order_management_system.service;


import com.example.e_commerce_order_management_system.requestDTO.AddressRequest;
import com.example.e_commerce_order_management_system.requestDTO.UserRequest;
import com.example.e_commerce_order_management_system.responseDTO.APIResponse;
import com.example.e_commerce_order_management_system.responseDTO.AddressResponse;
import com.example.e_commerce_order_management_system.responseDTO.CustomerDetails;
import com.example.e_commerce_order_management_system.responseDTO.UserResponse;
import org.springframework.http.ResponseEntity;

public interface UserService {

    UserResponse createUser(UserRequest userRequest);

    ResponseEntity<APIResponse<CustomerDetails>> getCustomerDetails(String customerUuid);

    UserResponse updateUser(UserRequest userRequest);

    void deleteCustomerAccount(String uuid);

    AddressResponse updateUserAddresses(AddressRequest addressRequest, String uuid);
}
