# Order Service — Angular integration changes

## New/updated endpoints

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| POST | `/auth/login` | Public | Login; returns `accessToken` and `tokenType` |
| POST | `/api/customer/create` | Public | Customer registration |
| GET | `/api/customer/me` | CUSTOMER JWT | Current customer's profile and role |
| GET | `/api/product?page=0&size=12&q=lamp&sort=price,asc` | Public | Paged catalogue with optional search and sort |
| DELETE | `/api/product/delete/{uuid}` | ADMIN JWT | Soft-delete a product |
| POST | `/api/product/{uuid}/image` | ADMIN JWT | Upload/replace product image (multipart field `file`, JPEG/PNG/WebP, max 5 MB) |
| GET | `/api/product/{uuid}/image` | Public | Product image bytes (use directly in `<img src>`) |
| DELETE | `/api/product/{uuid}/image` | ADMIN JWT | Remove product image |
| POST | `/api/orders/pay/{orderId}` | CUSTOMER JWT | Payment link for an order still in PENDING_PAYMENT |
| GET | `/api/product/get/{uuid}` | Public | Product details |
| POST | `/api/product/create` | ADMIN JWT | Create product |
| PUT | `/api/product/update` | ADMIN JWT | Update product |
| POST | `/api/orders/place` | CUSTOMER JWT | Checkout; requires `Idempotency-Key` header |
| GET | `/api/orders/my` | CUSTOMER JWT | Current customer's order history |
| GET | `/admin/dashboard` | ADMIN JWT | Dashboard metrics |
| GET | `/admin/orders?page=0&size=10&status=PAID` | ADMIN JWT | Paginated all-orders view, optional status filter |

All API response wrappers use `{ "message": "...", "data": ... }`. Product response includes `uuid` and `imageUrl` (relative path or `null`). See `CHANGES.md` for everything added.

## Configurable dashboard widgets

The admin dashboard supports saved SQL-powered widgets. The Angular configuration screen is `/manage/widgets`.

| Method | Endpoint | Access | Purpose |
|---|---|---|---|
| GET | `/admin/dashboard/widgets` | ADMIN JWT | List all saved widget configurations |
| GET | `/admin/dashboard/widgets/active` | ADMIN JWT | List widgets visible on the dashboard |
| POST | `/admin/dashboard/widgets/preview` | ADMIN JWT | Validate and preview a SELECT query before saving |
| POST | `/admin/dashboard/widgets` | ADMIN JWT | Create a widget |
| PUT | `/admin/dashboard/widgets/{uuid}` | ADMIN JWT | Update a widget |
| DELETE | `/admin/dashboard/widgets/{uuid}` | ADMIN JWT | Delete a widget |
| GET | `/admin/dashboard/widgets/{uuid}/data` | ADMIN JWT | Execute a saved widget query |

The widget table is created by the existing `spring.jpa.hibernate.ddl-auto=update` setting. Supported display types are `GRID_TABLE`, `KPI`, and `BAR`. The reporting query runner accepts one parsed `SELECT` statement against `orders`, `order_item`, and `product` only. It rejects write statements, multiple statements, SQL comments, system/metadata tables, locking clauses, and selected risky functions. Each query has a 3-second JDBC timeout and returns at most 100 rows.

**Production database permissions:** run the Order Service reporting queries with a dedicated MySQL account that has `SELECT` privileges only on the approved reporting tables. Do not use the application root account in production. The SQL parser and read-only transaction are additional safeguards, not a substitute for database privileges.

For example, create a read-only MySQL account (adjust the host and password for your environment):

```sql
CREATE USER 'dashboard_reader'@'localhost' IDENTIFIED BY 'use-a-strong-password';
GRANT SELECT ON ecommerce.orders TO 'dashboard_reader'@'localhost';
GRANT SELECT ON ecommerce.order_item TO 'dashboard_reader'@'localhost';
GRANT SELECT ON ecommerce.product TO 'dashboard_reader'@'localhost';
FLUSH PRIVILEGES;
```

Set `DASHBOARD_DB_USERNAME=dashboard_reader` and `DASHBOARD_DB_PASSWORD` to that account's password in the Order Service run configuration. The main application datasource continues using its existing write-enabled credentials.

Example queries:

```sql
SELECT order_status, COUNT(*) AS order_count
FROM orders
GROUP BY order_status
ORDER BY order_count DESC
```

```sql
SELECT SUM(total_amount) AS paid_revenue
FROM orders
WHERE order_status = 'PAID'
```

```sql
SELECT name, stock_available
FROM product
WHERE deleted = false AND stock_available <= 5
ORDER BY stock_available ASC
LIMIT 10
```

## Bootstrap first admin

If there is no existing ADMIN user, set `BOOTSTRAP_ADMIN_NAME`, `BOOTSTRAP_ADMIN_EMAIL`, `BOOTSTRAP_ADMIN_MOBILE`, and `BOOTSTRAP_ADMIN_PASSWORD` (minimum 12 characters) in the Order Service environment. The first admin is created once. Remove the bootstrap password from the environment after successful creation. Existing ADMIN accounts are not changed.

## Security and local setup

Set `JWT_SECRET` to the same random value in both microservices. Configure `ORDER_DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, and `PAYMENT_SERVICE_BASE_URL`. CORS allows `http://localhost:4200` for local Angular development; change it for your deployment origin.

Run the Order Service using its Gradle wrapper and Java 21. Use your existing MySQL, Redis, Kafka, and Debezium setup. Do not delete Kafka topics, volumes, offsets, or database records for this UI integration.
