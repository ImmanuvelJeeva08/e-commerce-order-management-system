package com.example.e_commerce_order_management_system.controller;

import com.example.e_commerce_order_management_system.requestDTO.AddressRequest;
import com.example.e_commerce_order_management_system.requestDTO.UserRequest;
import com.example.e_commerce_order_management_system.responseDTO.APIResponse;
import com.example.e_commerce_order_management_system.responseDTO.AddressResponse;
import com.example.e_commerce_order_management_system.responseDTO.CustomerDetails;
import com.example.e_commerce_order_management_system.responseDTO.UserResponse;
import com.example.e_commerce_order_management_system.service.UserService;
import com.example.e_commerce_order_management_system.repository.UserRepository;
import com.example.e_commerce_order_management_system.entity.User;
import com.example.e_commerce_order_management_system.utils.CopyFields;
import com.example.e_commerce_order_management_system.utils.MessageConstants;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import com.example.e_commerce_order_management_system.responseDTO.CurrentUserResponse;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.AccessDeniedException;

@RestController
@RequestMapping("/api/customer/")
@RequiredArgsConstructor
public class UserController {

    private final UserService userService;
    private final HttpServletRequest httpServletRequest;
    private final UserRepository userRepository;

    /** A customer may only read or change their own account (the uuid in the path or body must be theirs). */
    private void assertSelf(String uuid, Authentication authentication) {
        User caller = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user was not found"));
        if (uuid == null || !caller.getUuid().equals(uuid)) {
            throw new AccessDeniedException("You can only access your own account");
        }
    }

    @GetMapping("/me")
    public ResponseEntity<APIResponse<CurrentUserResponse>> currentUser(Authentication authentication) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalArgumentException("Authenticated user was not found"));
        CurrentUserResponse response = new CurrentUserResponse(
                user.getUuid(), user.getName(), user.getEmail(), user.getMobileNumber(), user.getRole().name());
        return ResponseEntity.ok(new APIResponse<>("Current user retrieved successfully", response));
    }

    @PostMapping("/create")
    public ResponseEntity<APIResponse<UserResponse>> createUser(@RequestBody UserRequest userRequest){
        UserResponse userResponse = userService.createUser(userRequest);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new APIResponse<>(MessageConstants.SUCCESSFULLY_CREATED, userResponse));
    }

    @GetMapping("/get/{uuid}")
    public ResponseEntity<APIResponse<CustomerDetails>> getUser(@PathVariable String uuid, Authentication authentication){
        assertSelf(uuid, authentication);
        return userService.getCustomerDetails(uuid);

    }

    @PutMapping("/update")
    public ResponseEntity<APIResponse<UserResponse>> updateUser(@RequestBody UserRequest userRequest, Authentication authentication){
        assertSelf(userRequest.uuid(), authentication);
        UserResponse userResponse = userService.updateUser(userRequest);
        return ResponseEntity.status(HttpStatus.OK)
                .body(new APIResponse<>(MessageConstants.SUCCESSFULLY_UPDATED, userResponse));
    }

    @DeleteMapping("/delete/{uuid}")
    public ResponseEntity<String> deleteCustomerAccount(@PathVariable String uuid, Authentication authentication){
        assertSelf(uuid, authentication);
        userService.deleteCustomerAccount(uuid);
        return ResponseEntity.status(HttpStatus.OK)
                .body(MessageConstants.SUCCESSFULLY_DELETED);
    }

    @PutMapping("/update/address/{uuid}")
    public ResponseEntity<APIResponse<AddressResponse>> updateCustomerAddresses(@RequestBody AddressRequest addressRequest,
                                                                            @PathVariable String uuid, Authentication authentication){
        assertSelf(uuid, authentication);
        AddressResponse addressResponse = userService.updateUserAddresses(addressRequest, uuid);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new APIResponse<>(MessageConstants.SUCCESSFULLY_UPDATED, addressResponse));

    }
}
