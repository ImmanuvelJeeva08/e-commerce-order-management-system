package com.example.aicustomersupportservice.tools;

import com.example.aicustomersupportservice.client.OrderServiceClient;
import com.example.aicustomersupportservice.client.PaymentServiceClient;
import com.example.aicustomersupportservice.dto.OrderDetailsForAssistant;
import com.example.aicustomersupportservice.dto.OrderListItem;
import com.example.aicustomersupportservice.dto.OrderListResult;
import com.example.aicustomersupportservice.dto.OrderResponse;
import com.example.aicustomersupportservice.dto.ProductForAssistant;
import com.example.aicustomersupportservice.service.OrderSelectionStore;
import org.springframework.ai.tool.annotation.Tool;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class OrderTools {
    private final OrderServiceClient orderServiceClient;
    private final PaymentServiceClient paymentServiceClient;
    private final OrderSelectionStore selectionStore;
    private final String accessToken;
    private final String authenticatedSubject;
    private final String conversationId;

    public OrderTools(OrderServiceClient orderServiceClient,
                      PaymentServiceClient paymentServiceClient,
                      OrderSelectionStore selectionStore,
                      String accessToken,
                      String authenticatedSubject,
                      String conversationId) {
        this.orderServiceClient = orderServiceClient;
        this.paymentServiceClient = paymentServiceClient;
        this.selectionStore = selectionStore;
        this.accessToken = accessToken;
        this.authenticatedSubject = authenticatedSubject;
        this.conversationId = conversationId;
    }

    @Tool(description = "Retrieve the authenticated customer's own orders. Use only after the customer specifies LATEST, OLDEST, or ALL. sortOrder must be LATEST or OLDEST; limit must be 1 to 20; offset is 0 for the first batch and increases by the previous batch size for more orders. Results include serial numbers.")
    public OrderListResult getMyOrders(String sortOrder, Integer limit, Integer offset) {
        System.out.println("authenticatedSubject = "+authenticatedSubject +" conversationId "+conversationId);
        selectionStore.clear(authenticatedSubject, conversationId);
        List<OrderResponse> orders = new ArrayList<>(orderServiceClient.getMyOrders(accessToken));
        orders.sort(Comparator.comparing(
                OrderResponse::dateCreated,
                Comparator.nullsLast(Comparator.naturalOrder())
        ));
        if (!"OLDEST".equalsIgnoreCase(sortOrder)) {
            java.util.Collections.reverse(orders);
        }

        int safeLimit = limit == null ? 5: Math.max(1, Math.min(limit, 5));
        int safeOffset = offset == null ? 0 : Math.max(0, offset);
        List<OrderResponse> selected = orders.stream().skip(safeOffset).limit(safeLimit).toList();
        selectionStore.replace(authenticatedSubject, conversationId,
                selected.stream().map(OrderResponse::orderId).toList());

        List<OrderListItem> result = new ArrayList<>();
        for (int i = 0; i < selected.size(); i++) {
            OrderResponse order = selected.get(i);
            result.add(new OrderListItem(i + 1, order.orderStatus(),
                    order.totalAmount(), order.currency(), order.dateCreated()));
        }
        return new OrderListResult(result, orders.size(), safeOffset,
                safeOffset + selected.size() < orders.size());
    }

    @Tool(description = "Retrieve full details for an order using the serial number from the most recently displayed order list. Do not pass an order ID. If no numbered list exists, ask the customer to display their orders first.")
    public Object getOrderDetails(int serialNumber) {
        String orderId = selectionStore.resolve(authenticatedSubject, conversationId, serialNumber);
        if (orderId == null) {
            return "That selection is no longer available. Please ask me to show your orders again.";
        }

        OrderResponse order = orderServiceClient.getOrderDetails(orderId, accessToken);
        return new OrderDetailsForAssistant(
                order.orderStatus(), order.totalAmount(), order.currency(), order.dateCreated(),
                order.items() == null ? List.of() : order.items().stream()
                        .map(item -> new OrderDetailsForAssistant.Item(
                                item.productName(), item.quantity(), item.price(), item.totalPrice()))
                        .toList()
        );
    }

    @Tool(description = "Retrieve payment status for the order selected by serial number from the most recently displayed order list. Do not accept payment IDs or provider transaction IDs.")
    public Object getPaymentStatus(int serialNumber) {
        String orderId = selectionStore.resolve(authenticatedSubject, conversationId, serialNumber);
        if (orderId == null) {
            return "That selection is no longer available. Please ask me to show your orders again.";
        }
        return paymentServiceClient.getPaymentStatus(orderId, accessToken);
    }

    @Tool(description = "Search the public product catalogue by a short product name or keyword. Return matching product names, prices, and stock availability. Do not invent products or prices.")
    public List<ProductForAssistant> searchProducts(String searchTerm) {
        if (searchTerm == null || searchTerm.isBlank()) return List.of();
        return orderServiceClient.searchProducts(searchTerm.trim()).stream()
                .map(product -> new ProductForAssistant(
                        product.name(), product.price(), product.stockAvailable()))
                .toList();
    }
}
