package com.example.e_commerce_order_management_system.service;

import net.sf.jsqlparser.parser.CCJSqlParserUtil;
import net.sf.jsqlparser.statement.Statement;
import net.sf.jsqlparser.statement.select.Select;
import net.sf.jsqlparser.util.TablesNamesFinder;
import org.springframework.stereotype.Component;

import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class DashboardWidgetSqlValidator {

    /*
     * The dashboard intentionally exposes only operational tables needed for aggregate reporting.
     * Customer, user, address, payment, and metadata tables are excluded to avoid exposing personal
     * or credential data through administrator-authored widgets.
     */
    private static final Set<String> ALLOWED_TABLES = Set.of("orders", "order_item", "product");
    private static final Pattern BLOCKED_SQL = Pattern.compile(
            "(?i)\\b(UNION|WITH|INTO|OUTFILE|DUMPFILE|CALL|DO|LOAD_FILE|SLEEP|BENCHMARK|" +
            "GET_LOCK|RELEASE_LOCK|CURRENT_USER|SESSION_USER|SYSTEM_USER|USER|DATABASE|VERSION|CONNECTION_ID|" +
            "LAST_INSERT_ID|ROW_COUNT|FOUND_ROWS|INFORMATION_SCHEMA|PERFORMANCE_SCHEMA|MYSQL|SYS|" +
            "FOR\\s+(UPDATE|SHARE)|LOCK\\s+IN\\s+SHARE\\s+MODE)\\b"
    );

    public void validate(String sql) {
        if (sql == null || sql.isBlank()) {
            throw new IllegalArgumentException("SQL query is required.");
        }
        if (sql.length() > 4000) {
            throw new IllegalArgumentException("SQL query must be 4000 characters or fewer.");
        }
        String trimmed = sql.trim();
        if (trimmed.contains(";") || trimmed.contains("--") ||
                trimmed.contains("/*") || trimmed.contains("*/") || trimmed.contains("#") || trimmed.contains("@")) {
            throw new IllegalArgumentException("Use one SELECT statement without comments or a trailing semicolon.");
        }
        if (BLOCKED_SQL.matcher(trimmed).find()) {
            throw new IllegalArgumentException("The query contains a clause or function that is not allowed.");
        }

        try {
            Statement statement = CCJSqlParserUtil.parse(trimmed);
            if (!(statement instanceof Select)) {
                throw new IllegalArgumentException("Only SELECT queries are allowed.");
            }

            Set<String> tables = new TablesNamesFinder().getTables(statement);
            if (tables.isEmpty()) {
                throw new IllegalArgumentException("The query must read from an approved reporting table.");
            }
            for (String table : tables) {
                String normalized = table.replace("`", "").toLowerCase(Locale.ROOT);
                if (!ALLOWED_TABLES.contains(normalized)) {
                    throw new IllegalArgumentException(
                            "Table '" + table + "' is not available for dashboard queries. Allowed tables: orders, order_item, product."
                    );
                }
            }
        } catch (IllegalArgumentException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new IllegalArgumentException("SQL query could not be parsed. Check the query syntax.", ex);
        }
    }
}
