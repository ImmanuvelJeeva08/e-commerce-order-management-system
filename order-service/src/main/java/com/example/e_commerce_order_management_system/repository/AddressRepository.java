package com.example.e_commerce_order_management_system.repository;

import com.example.e_commerce_order_management_system.entity.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AddressRepository extends JpaRepository<Address, String> {

    List<Address> findByCustomerUuid(String customerUuid);
}
