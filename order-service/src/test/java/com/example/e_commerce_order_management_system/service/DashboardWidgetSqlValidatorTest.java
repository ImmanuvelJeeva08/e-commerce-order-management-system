package com.example.e_commerce_order_management_system.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

class DashboardWidgetSqlValidatorTest {

    private final DashboardWidgetSqlValidator validator = new DashboardWidgetSqlValidator();

    @Test
    void acceptsAggregateSelectFromOrders() {
        assertDoesNotThrow(() -> validator.validate(
                "SELECT order_status, COUNT(*) AS order_count FROM orders GROUP BY order_status"
        ));
    }

    @Test
    void acceptsReadOnlyProductQuery() {
        assertDoesNotThrow(() -> validator.validate(
                "SELECT name, stock_available FROM product WHERE deleted = false ORDER BY stock_available ASC LIMIT 10"
        ));
    }

    @Test
    void rejectsDeleteStatement() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("DELETE FROM orders"));
    }

    @Test
    void rejectsUnapprovedTable() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("SELECT email FROM user"));
    }

    @Test
    void rejectsMultipleStatements() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("SELECT COUNT(*) FROM orders; DELETE FROM orders"));
    }

    @Test
    void rejectsLockingQuery() {
        assertThrows(IllegalArgumentException.class,
                () -> validator.validate("SELECT * FROM orders FOR UPDATE"));
    }
}
