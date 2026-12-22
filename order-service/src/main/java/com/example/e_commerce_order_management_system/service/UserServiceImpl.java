package com.example.e_commerce_order_management_system.service;

import com.example.e_commerce_order_management_system.config.SecurityConfigForStatelessAuthentication;
import com.example.e_commerce_order_management_system.entity.Address;
import com.example.e_commerce_order_management_system.entity.Customer;
import com.example.e_commerce_order_management_system.entity.Order;
import com.example.e_commerce_order_management_system.entity.User;
import com.example.e_commerce_order_management_system.enums.Role;
import com.example.e_commerce_order_management_system.exception.AddressNotFoundException;
import com.example.e_commerce_order_management_system.exception.UserNotFoundException;
import com.example.e_commerce_order_management_system.repository.AddressRepository;
import com.example.e_commerce_order_management_system.repository.CustomerRepository;
import com.example.e_commerce_order_management_system.repository.OrderRepository;
import com.example.e_commerce_order_management_system.repository.UserRepository;
import com.example.e_commerce_order_management_system.requestDTO.AddressRequest;
import com.example.e_commerce_order_management_system.requestDTO.UserRequest;
import com.example.e_commerce_order_management_system.responseDTO.*;
import com.example.e_commerce_order_management_system.utils.CopyFields;
import com.example.e_commerce_order_management_system.utils.MessageConstants;
import com.example.e_commerce_order_management_system.notification.NotificationOutboxService;
import org.springframework.transaction.annotation.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.annotation.Secured;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Objects;

@Service
@RequiredArgsConstructor
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final CustomerRepository customerRepository;
    private final OrderRepository orderRepository;
    private final AddressRepository addressRepository;
    private final NotificationOutboxService notificationOutboxService;

    @Override
    @Transactional
    public UserResponse createUser(UserRequest userRequest) {
        User user = new User();
        BeanUtils.copyProperties(userRequest, user);
        user.setPassword(SecurityConfigForStatelessAuthentication.passwordEncoder().encode(user.getPassword()));
        user.setRole(Role.CUSTOMER);
        userRepository.save(user);
        Customer customer = new Customer();
        customer.setUser(user);
        customer.setAddresses(CopyFields.setAddresses(userRequest.addresses(), customer));
        customerRepository.save(customer);
        notificationOutboxService.registrationCompleted(user);
        return CopyFields.createUserResponse(user);
    }

    public ResponseEntity<APIResponse<CustomerDetails>> getCustomerDetails(String customerUuid){
        Customer customer = customerRepository.findById(customerUuid)
                .orElseThrow(() -> new UserNotFoundException(MessageConstants.USER_NOT_FOUND));

        List<Order> orders = orderRepository.findByCustomerUuid(customerUuid);
        List<Address> addresses = addressRepository.findByCustomerUuid(customerUuid);

        CustomerDetails customerDetails = CopyFields.generateCustomerDetails(customer, orders, addresses);
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new APIResponse<>(MessageConstants.SUCCESSFULLY_OBTAINED, customerDetails));

    }

    @Override
    public UserResponse updateUser(UserRequest userRequest) {
        User user = userRepository.findByUuid(userRequest.uuid())
                .orElseThrow(() -> new UserNotFoundException(MessageConstants.USER_NOT_FOUND));
        String[] ignoreFields = { "uuid", "email", "role", "passrod", "dateCreated"};
        BeanUtils.copyProperties(userRequest, user, ignoreFields);
        user.setPassword(SecurityConfigForStatelessAuthentication.passwordEncoder().encode(user.getPassword()));

        userRepository.save(user);
        return CopyFields.createUserResponse(user);
    }

    @Override
    public void deleteCustomerAccount(String uuid) {
        if (!customerRepository.existsById(uuid)){
            throw new UserNotFoundException(MessageConstants.USER_NOT_FOUND);
        }

        Customer customer = customerRepository.findById(uuid)
                .orElseThrow(() -> new UserNotFoundException(MessageConstants.USER_NOT_FOUND));

        userRepository.delete(customer.getUser());
        customerRepository.deleteById(uuid);
    }

    @Override
    public AddressResponse updateUserAddresses(AddressRequest addressRequest,
                                                                            String uuid) {
        Customer customer = customerRepository.findById(uuid)
                .orElseThrow(() -> new UserNotFoundException(MessageConstants.USER_NOT_FOUND));

        Address address = customer.getAddresses()
                .stream()
                .filter(Objects::nonNull)
                .filter( address1 -> address1.getUuid().equals(addressRequest.uuid()))
                        .findAny().orElseThrow(() -> new AddressNotFoundException(MessageConstants.ADDRESS_NOT_FOUND));

        BeanUtils.copyProperties(addressRequest, address, "uuid");
        customerRepository.save(customer);
        return CopyFields.createAddressResponse(address);
    }
}
