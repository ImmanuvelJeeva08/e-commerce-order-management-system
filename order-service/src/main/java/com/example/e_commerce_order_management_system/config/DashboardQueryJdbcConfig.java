package com.example.e_commerce_order_management_system.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class DashboardQueryJdbcConfig {

    @Bean(destroyMethod = "close")
    public DashboardQueryJdbcClient dashboardQueryJdbcClient(
            @Value("${DASHBOARD_DB_URL:${spring.datasource.url}}") String jdbcUrl,
            @Value("${DASHBOARD_DB_USERNAME:${spring.datasource.username}}") String username,
            @Value("${DASHBOARD_DB_PASSWORD:${spring.datasource.password}}") String password) {
        return new DashboardQueryJdbcClient(jdbcUrl, username, password);
    }
}
