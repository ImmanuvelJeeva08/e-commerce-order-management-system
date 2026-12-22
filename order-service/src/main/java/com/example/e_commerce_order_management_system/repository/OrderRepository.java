package com.example.e_commerce_order_management_system.repository;

import com.example.e_commerce_order_management_system.entity.Order;
import com.example.e_commerce_order_management_system.enums.OrderStatus;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, String> {
    List<Order> findByCustomerUuid(String customerUuid);
    List<Order> findByCustomerUuidOrderByDateCreatedDesc(String customerUuid);
    Page<Order> findAllByOrderByDateCreatedDesc(Pageable pageable);
    long countByOrderStatus(OrderStatus orderStatus);

    Page<Order> findByOrderStatus(OrderStatus orderStatus, Pageable pageable);

    @Query("select o.orderStatus, count(o) from Order o group by o.orderStatus")
    List<Object[]> countGroupedByStatus();

    @Query("select sum(o.totalAmount) from Order o where o.orderStatus = :status")
    BigDecimal sumTotalAmountByOrderStatus(@Param("status") OrderStatus status);

    @Query("SELECT o from Order o where o.uuid = :orderId and o.customer.uuid = :customerId")
    Optional<Order> findByUuidAndCustomerId(String orderId, String customerId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.uuid = :orderId")
    Optional<Order> findByIdForUpdate(@Param("orderId") String orderId);

    Optional<Order> findByCustomer_UuidAndIdempotencyKey(String customerId, String idempotencyKey);
}
