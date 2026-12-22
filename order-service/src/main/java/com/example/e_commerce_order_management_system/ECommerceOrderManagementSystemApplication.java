package com.example.e_commerce_order_management_system;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.ArrayList;
import java.util.List;

@SpringBootApplication
@EnableScheduling
public class ECommerceOrderManagementSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(ECommerceOrderManagementSystemApplication.class, args);
    }

}
