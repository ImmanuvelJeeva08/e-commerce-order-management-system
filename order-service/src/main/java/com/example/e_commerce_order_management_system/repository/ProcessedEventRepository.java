package com.example.e_commerce_order_management_system.repository;

import com.example.e_commerce_order_management_system.entity.ProcessedPaymentEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface ProcessedEventRepository extends JpaRepository<ProcessedPaymentEvent, String> {
}
