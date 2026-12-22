package com.example.e_commerce_order_management_system.repository;

import com.example.e_commerce_order_management_system.entity.NotificationOutboxEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface NotificationOutboxRepository extends JpaRepository<NotificationOutboxEvent, String> {
    List<NotificationOutboxEvent> findTop50ByPublishedFalseOrderByCreatedAtAsc();
}
