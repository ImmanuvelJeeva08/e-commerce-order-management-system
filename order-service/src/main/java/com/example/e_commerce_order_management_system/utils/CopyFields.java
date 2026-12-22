package com.example.e_commerce_order_management_system.utils;

import com.example.e_commerce_order_management_system.entity.*;
import com.example.e_commerce_order_management_system.requestDTO.AddressRequest;
import com.example.e_commerce_order_management_system.responseDTO.*;
import org.springframework.beans.BeanUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class CopyFields {

    public static List<AddressResponse> setAddressReponse(List<Address> addressList){
        List<AddressResponse> list = new ArrayList<>();
        addressList.forEach( address -> {
            list.add(
                    new AddressResponse(address.getAddressLine1(), address.getAddressLine2(), address.getCity(),
                            address.getState(), address.getCountry(), address.getPostalCode())
            );
        });
        return list;
    }

    public static List<Address> setAddresses(List<AddressRequest> addressRequestList, Customer customer){
        List<Address> addresses = addressRequestList
                .stream()
                .map(addressRequest -> {
                    Address address = new Address();
                    BeanUtils.copyProperties(addressRequest, address);
                    address.setCustomer(customer);
                    return address;
                })
                .collect(Collectors.toList());
        return addresses;
    }

    public static OrderResponse mapToResponse(Order order) {

        List<OrderItemResponse> itemResponses =
                order.getOrderItems()
                        .stream()
                        .map(item -> new OrderItemResponse(
                                item.getProduct().getUuid(),
                                item.getProduct().getName(),
                                item.getQuantity(),
                                item.getPrice(),
                                item.getPrice()
                                        .multiply(
                                                BigDecimal.valueOf(
                                                        item.getQuantity()
                                                )
                                        )
                        ))
                        .toList();

        return new OrderResponse(
                order.getUuid(),
                order.getCustomer().getUuid(),
                order.getOrderStatus().toString(),
                itemResponses,
                order.getTotalAmount(),
                "INR",
                order.getDateCreated()
        );
    }

    /** Public, cache-friendly image URL. The ?v= part changes whenever the image is replaced. */
    private static String imageUrl(Product product) {
        if (product.getImageFileName() == null) {
            return null;
        }
        return "/api/product/" + product.getUuid() + "/image?v=" + product.getImageFileName();
    }

    public static ProductResponse response(Product product){
        return new ProductResponse(
                product.getUuid(),
                product.getName(),
                product.getPrice(),
                product.getStockAvailable(),
                product.getDateCreated(),
                product.getDateModified(),
                imageUrl(product)
        );
    }

    public static UserResponse createUserResponse(User user){
        return new UserResponse(
                user.getUuid(),
                user.getName(),
                user.getEmail(),
                user.getMobileNumber()
        );
    }

    public static UserResponse createCustomerResponse(Customer customer){
        User user = customer.getUser();
        return new UserResponse(
                customer.getUuid(),
                user.getName(),
                user.getEmail(),
                user.getMobileNumber()
        );
    }

    public static AddressResponse createAddressResponse(Address address) {
        return new AddressResponse(
                address.getAddressLine1(),
                address.getAddressLine2(),
                address.getCity(),
                address.getState(),
                address.getCountry(),
                address.getPostalCode()
        );
    }

    public static CustomerDetails generateCustomerDetails(Customer customer, List<Order> orders, List<Address> addresses) {
        User user = customer.getUser();
        UserResponse userResponse = new UserResponse(customer.getUuid(), user.getName(), user.getEmail(), user.getMobileNumber());
        List<OrderResponse> orderResponse = orders.stream().map(CopyFields::mapToResponse).toList();
        List<AddressResponse> addressResponses = addresses.stream().map(CopyFields::createAddressResponse).toList();
        return new CustomerDetails(userResponse, orderResponse, addressResponses);
    }
}
