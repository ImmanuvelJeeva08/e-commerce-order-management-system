# Configurable Admin Dashboard Widgets

The admin area includes two separate screens:

- `/manage/dashboard` — standard store KPIs, saved custom widgets, and the recent-orders table.
- `/manage/widgets` — create, preview, edit, activate/deactivate, and delete custom widgets.

## Run locally

1. Start MySQL, Redis, Kafka, and the other infrastructure you already use.
2. Start the Order Service on `http://localhost:8080`.
3. Start Angular from this folder with `npm install` (or `npm ci` when using the lockfile), then `npm start`.
4. Sign in with an ADMIN account and open **Widget Configuration** from the left navigation.

The existing Angular dev proxy forwards `/admin` to the Order Service, and the existing JWT interceptor adds the administrator token.

## Example queries

Orders grouped by status:

```sql
SELECT order_status, COUNT(*) AS order_count
FROM orders
GROUP BY order_status
ORDER BY order_count DESC
```

Paid revenue:

```sql
SELECT SUM(total_amount) AS paid_revenue
FROM orders
WHERE order_status = 'PAID'
```

Low-stock products:

```sql
SELECT name, stock_available
FROM product
WHERE deleted = false AND stock_available <= 5
ORDER BY stock_available ASC
LIMIT 10
```

## Query guardrails

The Order Service parses each query before saving or running it. Only one `SELECT` statement is accepted, and the only allowed tables are `orders`, `order_item`, and `product`. System tables and user/customer/address tables are not exposed through this feature. SQL comments, multiple statements, write statements, locking clauses, and selected risky functions are rejected. Queries have a 3-second timeout and return at most 100 rows.

For production, configure the reporting connection with a dedicated MySQL account that has `SELECT` privileges only on the approved tables. The application-side validator is a second line of defense, not a replacement for database permissions.
