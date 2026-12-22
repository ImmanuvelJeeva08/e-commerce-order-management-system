package com.example.e_commerce_order_management_system.repository;

import com.example.e_commerce_order_management_system.entity.DashboardWidget;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface DashboardWidgetRepository extends JpaRepository<DashboardWidget, String> {
    List<DashboardWidget> findAllByOrderByDisplayOrderAscCreatedAtAsc();
    List<DashboardWidget> findAllByActiveTrueOrderByDisplayOrderAscCreatedAtAsc();
}
