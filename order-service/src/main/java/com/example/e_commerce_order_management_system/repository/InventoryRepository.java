package com.example.e_commerce_order_management_system.repository;

import com.example.e_commerce_order_management_system.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.Optional;

@Repository
public interface InventoryRepository extends JpaRepository<Product, String> {
    Page<Product> findAllByOrderByDateCreatedDesc(Pageable pageable);

    @Query("""
        SELECT p FROM Product p
        WHERE p.deleted = false
        AND (
            LOWER(p.name) LIKE LOWER(CONCAT('%', :query, '%'))
            OR STR(p.price) LIKE CONCAT('%', :query, '%')
            OR STR(p.stockAvailable) LIKE CONCAT('%', :query, '%')
        )
        """)
    Page<Product> findByDeletedFalseAndNameContainingIgnoreCase(@Param("query") String query,
                                                                Pageable pageable);

    long countByDeletedFalse();

    long countByDeletedFalseAndStockAvailableLessThanEqual(BigDecimal threshold);

    @Query("SELECT p.stockAvailable FROM Product p WHERE p.uuid = :uuid AND p.deleted = false")
    Optional<BigDecimal> findStockAvailableByUuid(@Param("uuid") String uuid);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.uuid = :uuid")
    Optional<Product> findByUuidForUpdate(String uuid);

    @Modifying
    @Query("update Product p set p.price = p.price + :price, p.stockAvailable = p.stockAvailable + :stock where p.uuid = :uuid")
    int updateProduct(@Param("uuid") String uuid, @Param("price") BigDecimal price, @Param("stock") BigDecimal stock);
}
