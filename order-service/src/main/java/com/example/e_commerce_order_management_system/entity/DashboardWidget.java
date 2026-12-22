package com.example.e_commerce_order_management_system.entity;

import com.example.e_commerce_order_management_system.enums.DashboardWidgetChartType;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "dashboard_widgets")
@Getter
@Setter
public class DashboardWidget {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private String uuid;

    @Column(nullable = false, length = 80)
    private String title;

    @Column(length = 240)
    private String description;

    @Lob
    @Column(nullable = false, columnDefinition = "TEXT")
    private String querySql;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private DashboardWidgetChartType chartType = DashboardWidgetChartType.GRID_TABLE;

    @Column(nullable = false)
    private Integer gridColumns = 2;

    @Column(nullable = false)
    private Integer displayOrder = 0;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(nullable = false)
    private LocalDateTime updatedAt;

    @PrePersist
    void onCreate() {
        LocalDateTime now = LocalDateTime.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
