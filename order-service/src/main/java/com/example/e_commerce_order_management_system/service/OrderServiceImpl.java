package com.example.e_commerce_order_management_system.service;

import com.example.e_commerce_order_management_system.entity.*;
import com.example.e_commerce_order_management_system.enums.OrderStatus;
import com.example.e_commerce_order_management_system.event.OrderCreatedEvent;
import com.example.e_commerce_order_management_system.event.PaymentSucceededEvent;
import com.example.e_commerce_order_management_system.exception.InsufficientStockException;
import com.example.e_commerce_order_management_system.exception.OrderNotFoundException;
import com.example.e_commerce_order_management_system.exception.ProductNotFoundException;
import com.example.e_commerce_order_management_system.exception.UserNotFoundException;
import com.example.e_commerce_order_management_system.repository.*;
import com.example.e_commerce_order_management_system.requestDTO.OrderItemRequest;
import com.example.e_commerce_order_management_system.requestDTO.OrderRequest;
import com.example.e_commerce_order_management_system.responseDTO.APIResponse;
import com.example.e_commerce_order_management_system.responseDTO.OrderResponse;
import com.example.e_commerce_order_management_system.utils.AfterCommit;
import com.example.e_commerce_order_management_system.utils.CopyFields;
import com.example.e_commerce_order_management_system.utils.MessageConstants;
import com.example.e_commerce_order_management_system.notification.NotificationOutboxService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;

@Service
@RequiredArgsConstructor
public class OrderServiceImpl implements OrderService{

    private final CustomerRepository customerRepository;
    private final InventoryRepository inventoryRepository;
    private final OrderRepository orderRepository;
    private final RedisInventoryReservationService redisInventoryReservationService;
    private final ProcessedEventRepository processedEvents;
    private final CheckoutRequestHasher checkoutRequestHasher;
    private final ProductCacheEvictor productCacheEvictor;
    private final NotificationOutboxService notificationOutboxService;

    @Override
    @Transactional
    public OrderResponse createOrder(OrderRequest orderRequest, String idempotencyKey) {

        if (orderRequest == null
                || orderRequest.customerId() == null
                || orderRequest.customerId().isBlank()
                || orderRequest.items() == null
                || orderRequest.items().isEmpty()) {
            throw new IllegalArgumentException("Customer and at least one order item are required");
        }

        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 100) {
            throw new IllegalArgumentException("Idempotency-Key header is required and must not exceed 100 characters");
        }

        // Aggregate duplicate product lines and validate before hashing or
        // performing any external Redis operation.
        Map<String, Integer> requestedQuantities = new TreeMap<>();

        for (OrderItemRequest itemRequest : orderRequest.items()) {
            if (itemRequest == null
                    || itemRequest.productId() == null
                    || itemRequest.productId().isBlank()
                    || itemRequest.quantity() == null
                    || itemRequest.quantity() <= 0) {
                throw new IllegalArgumentException("Every order item needs a product ID and positive quantity");
            }

            try {
                requestedQuantities.merge(
                        itemRequest.productId(),
                        itemRequest.quantity(),
                        (current, added) -> Math.addExact(current, added)
                );
            } catch (ArithmeticException ex) {
                throw new IllegalArgumentException("Requested product quantity is too large", ex);
            }
        }

        String requestHash = checkoutRequestHasher.hash(orderRequest);

        // Serializes concurrent checkout attempts for the same customer, so the
        // same idempotency key cannot create two orders.
        Customer customer = customerRepository.findByIdForUpdate(orderRequest.customerId())
                .orElseThrow(() ->
                        new UserNotFoundException(MessageConstants.USER_NOT_FOUND));

        Optional<Order> existingOrder =
                orderRepository.findByCustomer_UuidAndIdempotencyKey(
                        customer.getUuid(),
                        idempotencyKey
                );

        if (existingOrder.isPresent()) {
            Order existing = existingOrder.get();

            if (!existing.getRequestHash().equals(requestHash)) {
                throw new IllegalArgumentException(
                        "Idempotency key was already used with a different checkout request"
                );
            }

            return CopyFields.mapToResponse(existing);
        }

        // A product gets one Redis reservation and one OrderItem per order.
        Order order = new Order();
        order.setCustomer(customer);

        List<OrderItem> orderItems = new ArrayList<>();
        Set<String> touchedProducts = new HashSet<>();
        BigDecimal totalAmount = BigDecimal.ZERO;

        for (Map.Entry<String, Integer> requested : requestedQuantities.entrySet()) {

            String productId = requested.getKey();
            int quantity = requested.getValue();
            BigDecimal quantityAmount = BigDecimal.valueOf(quantity);

            String reservationId = RedisInventoryReservationService.reservationId(
                    customer.getUuid(),
                    idempotencyKey,
                    productId
            );

            RedisInventoryReservationService.ReserveResult reservationResult =
                    redisInventoryReservationService.reserve(
                            productId,
                            reservationId,
                            quantity
                    );

            if (reservationResult ==
                    RedisInventoryReservationService.ReserveResult.INSUFFICIENT_STOCK) {
                throw new InsufficientStockException(
                        "Insufficient stock for product: " + productId
                );
            }

            // Redis is outside the MySQL transaction. If any later DB operation
            // rolls back, compensate the Redis reservation after rollback.
            AfterCommit.onRollback(() -> releaseRedisReservationAfterRollback(
                    productId,
                    reservationId,
                    quantity
            ));

            // MySQL remains the durable source of truth. The row lock and stock
            // check protect against stale Redis counters or concurrent admin edits.
            Product product = inventoryRepository.findByUuidForUpdate(productId)
                    .orElseThrow(() -> new ProductNotFoundException("Product not found"));

            if (product.isDeleted()) {
                throw new ProductNotFoundException("Product not found");
            }

            if (product.getStockAvailable().compareTo(quantityAmount) < 0) {
                throw new InsufficientStockException(
                        "Insufficient stock for product: " + product.getName()
                );
            }

            product.setStockAvailable(
                    product.getStockAvailable().subtract(quantityAmount)
            );

            OrderItem orderItem = new OrderItem();
            orderItem.setOrder(order);
            orderItem.setProduct(product);
            orderItem.setQuantity(quantity);
            orderItem.setPrice(product.getPrice());

            totalAmount = totalAmount.add(
                    product.getPrice().multiply(quantityAmount)
            );

            orderItems.add(orderItem);
            touchedProducts.add(productId);
        }

        order.setOrderItems(orderItems);
        order.setTotalAmount(totalAmount);
        order.setOrderStatus(OrderStatus.PENDING_PAYMENT);
        order.setIdempotencyKey(idempotencyKey);
        order.setRequestHash(requestHash);

        Order savedOrder = orderRepository.save(order);

        productCacheEvictor.evictAfterCommit(touchedProducts);

        return CopyFields.mapToResponse(savedOrder);
    }

    private void releaseRedisReservationAfterRollback(
            String productId,
            String reservationId,
            int quantity) {

        redisInventoryReservationService.release(
                productId,
                reservationId,
                quantity
        );
    }

    private void commitRedisReservationsAfterCommit(Order order) {
        List<RedisReservationCommand> commands = redisReservationCommands(order);

        AfterCommit.run(() -> {
            for (RedisReservationCommand command : commands) {
                redisInventoryReservationService.commit(
                        command.productId(),
                        command.reservationId(),
                        command.quantity()
                );
            }
        });
    }

    private void releaseRedisReservationsAfterCommit(Order order) {
        List<RedisReservationCommand> commands = redisReservationCommands(order);

        AfterCommit.run(() -> {
            for (RedisReservationCommand command : commands) {
                redisInventoryReservationService.release(
                        command.productId(),
                        command.reservationId(),
                        command.quantity()
                );
            }
        });
    }

    private List<RedisReservationCommand> redisReservationCommands(Order order) {
        String customerId = order.getCustomer().getUuid();
        String idempotencyKey = order.getIdempotencyKey();

        return order.getOrderItems().stream()
                .map(item -> {
                    String productId = item.getProduct().getUuid();
                    String reservationId = RedisInventoryReservationService.reservationId(
                            customerId,
                            idempotencyKey,
                            productId
                    );

                    return new RedisReservationCommand(
                            productId,
                            reservationId,
                            item.getQuantity()
                    );
                })
                .toList();
    }

    private record RedisReservationCommand(
            String productId,
            String reservationId,
            int quantity
    ) {
    }
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void send(OrderCreatedEvent orderCreatedEvent){
        System.out.println("SPRING EVENT CALLED "+orderCreatedEvent.eventId() +" "+orderCreatedEvent.orderId());
    }

    @Override
//    @Cacheable(value = "order", key = "#orderId")
    public OrderResponse getOrderByOrderId(String orderId) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));

        return CopyFields.mapToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public OrderResponse getOrderByOrderIdAndCustomerId(String orderId, String customerId) {
        Order order = orderRepository.findByUuidAndCustomerId(orderId, customerId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));
        return CopyFields.mapToResponse(order);
    }

    @Override
    @Transactional(readOnly = true)
    public ResponseEntity<APIResponse<List<OrderResponse>>> getAllCustomerOrders(String customerId) {

        if (!customerRepository.existsById(customerId)){
            throw new UserNotFoundException(MessageConstants.USER_NOT_FOUND);
        }

        List<Order> orders = orderRepository.findByCustomerUuidOrderByDateCreatedDesc(customerId);
        List<OrderResponse> responseList = orders.stream().map(CopyFields::mapToResponse).toList();
        return ResponseEntity
                .status(HttpStatus.OK)
                .body(new APIResponse<>("Order Successfully Found", responseList));
    }

    @Override
    @Transactional
    public OrderResponse cancelOrder(String orderId) {

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));

        if (order.getOrderStatus() == OrderStatus.CANCELLED) {
            // Idempotent retry: also gives a failed Redis release callback a
            // chance to complete without restoring MySQL stock a second time.
            releaseRedisReservationsAfterCommit(order);
            return CopyFields.mapToResponse(order);
        }

        // PAID orders require a refund flow. Only orders awaiting payment can
        // be cancelled and have their inventory restored here.
        if (order.getOrderStatus() != OrderStatus.PENDING_PAYMENT
                && order.getOrderStatus() != OrderStatus.CREATED) {
            throw new IllegalStateException(
                    "Only orders that are waiting for payment can be cancelled");
        }

        for (OrderItem orderItem : order.getOrderItems()) {
            String productId = orderItem.getProduct().getUuid();

            Product product = inventoryRepository.findByUuidForUpdate(productId)
                    .orElseThrow(() -> new ProductNotFoundException("Product not found"));

            product.setStockAvailable(
                    product.getStockAvailable()
                            .add(BigDecimal.valueOf(orderItem.getQuantity()))
            );
        }

        order.setOrderStatus(OrderStatus.CANCELLED);
        notificationOutboxService.orderEvent("ORDER_CANCELLED", order, Map.of("reason", "Customer cancelled the order"));

        productCacheEvictor.evictAfterCommit(
                order.getOrderItems().stream()
                        .map(item -> item.getProduct().getUuid())
                        .toList()
        );

        releaseRedisReservationsAfterCommit(order);

        return CopyFields.mapToResponse(order);
    }

    @Transactional
    public void markAsPaid(PaymentSucceededEvent event) {

        if (event == null
                || event.eventId() == null
                || event.eventId().isBlank()
                || event.orderId() == null
                || event.orderId().isBlank()
                || event.paymentId() == null
                || event.paymentId().isBlank()
                || event.providerPaymentId() == null
                || event.providerPaymentId().isBlank()
                || event.amountPaise() <= 0
                || !"INR".equals(event.currency())
                || event.paidAt() == null) {
            throw new IllegalArgumentException("Invalid PaymentSucceeded event");
        }

        // If the DB transaction committed but Redis was temporarily unavailable,
        // a redelivered event retries the idempotent Redis commit operation.
        if (processedEvents.existsById(event.eventId())) {
            orderRepository.findById(event.orderId())
                    .filter(order -> order.getOrderStatus() == OrderStatus.PAID)
                    .ifPresent(this::commitRedisReservationsAfterCommit);
            return;
        }

        Order order = orderRepository.findByIdForUpdate(event.orderId())
                .orElseThrow(() -> new OrderNotFoundException(
                        "Order not found: " + event.orderId()));

        if (processedEvents.existsById(event.eventId())) {
            if (order.getOrderStatus() == OrderStatus.PAID) {
                commitRedisReservationsAfterCommit(order);
            }
            return;
        }

        BigDecimal paidAmount = BigDecimal.valueOf(event.amountPaise(), 2);

        if (order.getTotalAmount().compareTo(paidAmount) != 0) {
            throw new IllegalStateException(
                    "Payment amount does not match order amount");
        }

        if (order.getOrderStatus() == OrderStatus.PAID) {
            boolean samePayment =
                    Objects.equals(order.getPaymentId(), event.paymentId())
                            && Objects.equals(
                                    order.getProviderPaymentId(),
                                    event.providerPaymentId());

            if (!samePayment) {
                throw new IllegalStateException(
                        "Order already paid using another payment");
            }

            processedEvents.save(new ProcessedPaymentEvent(
                    event.eventId(),
                    event.orderId(),
                    "PaymentSucceeded"
            ));

            commitRedisReservationsAfterCommit(order);
            return;
        }

        if (order.getOrderStatus() != OrderStatus.PENDING_PAYMENT) {
            throw new IllegalStateException(
                    "Order cannot transition to PAID from " + order.getOrderStatus());
        }

        if (order.getPaymentId() != null
                && !order.getPaymentId().equals(event.paymentId())) {
            throw new IllegalStateException("Payment attempt does not match order");
        }

        order.markPaid(
                event.paymentId(),
                event.providerPaymentId(),
                event.paidAt()
        );

        processedEvents.save(new ProcessedPaymentEvent(
                event.eventId(),
                event.orderId(),
                "PaymentSucceeded"
        ));
        notificationOutboxService.orderEvent("ORDER_CONFIRMED", order, Map.of("paymentId", event.paymentId(), "providerPaymentId", event.providerPaymentId()));

        // Stock was already deducted during checkout. This only changes the
        // reservation state; it must not decrement stock a second time.
        commitRedisReservationsAfterCommit(order);
    }

    @Transactional
    public void failPaymentAndRestoreInventory(String orderId, String eventId) {
        closePaymentAndRestoreInventory(
                orderId,
                eventId,
                OrderStatus.PAYMENT_FAILED,
                "PaymentLinkCreationFailed"
        );
    }

    @Transactional
    public void closePaymentAndRestoreInventory(
            String orderId,
            String eventId,
            OrderStatus terminalStatus,
            String eventType) {

        if (eventId == null || eventId.isBlank()) {
            throw new IllegalArgumentException("Payment event ID is required");
        }

        if (!isInventoryReleasedStatus(terminalStatus)
                || terminalStatus == OrderStatus.PAID) {
            throw new IllegalArgumentException("Invalid terminal order status for inventory release");
        }

        if (processedEvents.existsById(eventId)) {
            orderRepository.findById(orderId)
                    .filter(order -> isInventoryReleasedStatus(order.getOrderStatus()))
                    .ifPresent(this::releaseRedisReservationsAfterCommit);
            return;
        }

        Order order = orderRepository.findByIdForUpdate(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found: " + orderId));

        if (processedEvents.existsById(eventId)) {
            if (isInventoryReleasedStatus(order.getOrderStatus())) {
                releaseRedisReservationsAfterCommit(order);
            }
            return;
        }

        // A payment-success event may race with a link-closed event. Never
        // restore stock after the order has already been paid.
        if (order.getOrderStatus() == OrderStatus.PAID) {
            processedEvents.save(new ProcessedPaymentEvent(
                    eventId,
                    orderId,
                    eventType
            ));
            return;
        }

        if (order.getOrderStatus() == OrderStatus.PENDING_PAYMENT
                || order.getOrderStatus() == OrderStatus.CREATED) {

            for (OrderItem item : order.getOrderItems()) {
                String productId = item.getProduct().getUuid();

                Product product = inventoryRepository.findByUuidForUpdate(productId)
                        .orElseThrow(() -> new ProductNotFoundException("Product not found"));

                product.setStockAvailable(
                        product.getStockAvailable()
                                .add(BigDecimal.valueOf(item.getQuantity()))
                );
            }

            order.setOrderStatus(terminalStatus);
            String notificationType = switch (terminalStatus) {
                case PAYMENT_FAILED -> "PAYMENT_FAILED";
                case PAYMENT_EXPIRED -> "PAYMENT_LINK_EXPIRED";
                case PAYMENT_CANCELLED -> "PAYMENT_LINK_CANCELLED";
                case CANCELLED -> "ORDER_CANCELLED";
                default -> "ORDER_STATUS_UPDATED";
            };
            notificationOutboxService.orderEvent(notificationType, order, Map.of("reason", eventType));

            productCacheEvictor.evictAfterCommit(
                    order.getOrderItems().stream()
                            .map(item -> item.getProduct().getUuid())
                            .toList()
            );

            releaseRedisReservationsAfterCommit(order);

        } else if (isInventoryReleasedStatus(order.getOrderStatus())) {
            // A different terminal event may already have restored MySQL stock.
            // Retry only the idempotent Redis release; never add stock again.
            releaseRedisReservationsAfterCommit(order);
        }

        processedEvents.save(new ProcessedPaymentEvent(
                eventId,
                orderId,
                eventType
        ));
    }

    private boolean isInventoryReleasedStatus(OrderStatus status) {
        return status == OrderStatus.PAYMENT_FAILED
                || status == OrderStatus.PAYMENT_EXPIRED
                || status == OrderStatus.PAYMENT_CANCELLED
                || status == OrderStatus.CANCELLED;
    }

    public void publishOrderPlacedEvent(String orderId, String paymentUrl) {

        Order order = orderRepository.findById(orderId)
                .orElseThrow(() -> new OrderNotFoundException("Order not found"));

        notificationOutboxService.orderEvent("ORDER_PLACED", order, Map.of("paymentUrl", paymentUrl));
    }
}
