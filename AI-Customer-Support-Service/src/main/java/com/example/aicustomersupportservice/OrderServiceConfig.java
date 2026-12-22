package com.example.aicustomersupportservice;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class OrderServiceConfig {

    @Bean
    public RestClient orderRestClient(@Value("${order.service.baseurl}") String url){
        return RestClient.builder()
                .baseUrl(url)
                .build();
    }
}
