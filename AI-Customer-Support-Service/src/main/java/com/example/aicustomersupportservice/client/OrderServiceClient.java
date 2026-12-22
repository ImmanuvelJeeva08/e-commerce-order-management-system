package com.example.aicustomersupportservice.client;

import com.example.aicustomersupportservice.dto.APIResponse;
import com.example.aicustomersupportservice.dto.OrderResponse;
import com.example.aicustomersupportservice.dto.ProductResponse;
import com.example.aicustomersupportservice.dto.ProductSearchPage;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.stereotype.Component;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.web.client.RestClient;

import java.util.List;

@Component
public class OrderServiceClient {
    private final RestClient client;

    public OrderServiceClient(@Qualifier("orderRestClient") RestClient orderRestClient) {
        this.client = orderRestClient;
    }

    public List<OrderResponse> getMyOrders(String accessToken) {
        APIResponse<List<OrderResponse>> response = client.get()
                .uri("/api/orders/my")
                .headers(headers -> headers.setBearerAuth(accessToken))
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
        return response == null || response.getData() == null ? List.of() : response.getData();
    }

    public OrderResponse getOrderDetails(String orderId, String accessToken) {
        APIResponse<OrderResponse> response = client.get()
                .uri("/api/orders/get/{orderId}", orderId)
                .headers(headers -> headers.setBearerAuth(accessToken))
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
        if (response == null || response.getData() == null) {
            throw new IllegalStateException("Order details are unavailable.");
        }
        return response.getData();
    }

    public List<ProductResponse> searchProducts(String searchTerm) {
        APIResponse<ProductSearchPage<ProductResponse>> response = client.get()
                .uri(uri -> uri.path("/api/product")
                        .queryParam("q", searchTerm)
                        .queryParam("page", 0)
                        .queryParam("size", 8)
                        .build())
                .retrieve()
                .body(new ParameterizedTypeReference<>() { });
        return response == null || response.getData() == null || response.getData().content() == null
                ? List.of() : response.getData().content();
    }
}
