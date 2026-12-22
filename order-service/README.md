# E-Commerce Order Management Service

Spring Boot Order Service for the e-commerce microservices application. The service owns customer registration/authentication, products/inventory, order creation, idempotent checkout, customer order history, admin reporting, and the order side of payment event processing.

## Frontend API additions

See `README-FRONTEND-INTEGRATION.md` for the full endpoint table and payload details. Main endpoints:

- `POST /auth/login`
- `POST /api/customer/create`
- `GET /api/customer/me`
- `GET /api/product?page=0&size=12`
- `GET /api/product/get/{uuid}`
- `POST /api/product/create` (ADMIN)
- `PUT /api/product/update` (ADMIN)
- `POST /api/orders/place` (CUSTOMER; requires `Idempotency-Key`)
- `GET /api/orders/my` (CUSTOMER)
- `GET /admin/dashboard` (ADMIN)
- `GET /admin/orders?page=0&size=10` (ADMIN)

## Redis flash-sale inventory reservation

See [REDIS-INVENTORY-RESERVATION.md](REDIS-INVENTORY-RESERVATION.md) for the Lua-based atomic stock reservation flow, MySQL consistency checks, and payment-success/failure/expiry handling.

## Configure environment

Copy `.env.example` values into your IDE Run Configuration or shell. Use a unique shared `JWT_SECRET` in both microservices. Set database credentials and the bootstrap admin credentials. The first ADMIN is created only when no ADMIN already exists; use a unique email and a password of at least 12 characters. Remove `BOOTSTRAP_ADMIN_PASSWORD` after the first successful startup.

## Run

Requirements: Java 21, MySQL, Redis, Kafka and the existing Debezium Connect deployment.

Windows:

```powershell
$env:DB_PASSWORD = "your-mysql-password"
$env:JWT_SECRET = "same-random-secret-as-payment-service-at-least-32-chars"
$env:BOOTSTRAP_ADMIN_NAME = "Store Administrator"
$env:BOOTSTRAP_ADMIN_EMAIL = "admin@example.com"
$env:BOOTSTRAP_ADMIN_MOBILE = "9999999999"
$env:BOOTSTRAP_ADMIN_PASSWORD = "use-a-unique-long-password"
.\gradlew.bat bootRun
```

The service defaults to port `8080`. The Payment Service must use the same JWT secret and run on port `8082`.

## Local CORS

CORS allows `http://localhost:4200` for Angular development. Change this allowlist to the exact production frontend origin before deployment.
