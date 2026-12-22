# Redis inventory reservation

This implementation uses an atomic Redis Lua reservation rather than a separate `SET NX` distributed lock. Redis runs each script atomically, so competing requests cannot interleave the stock check and decrement. It keeps the current checkout contract:

1. Angular calls `POST /api/orders/place`.
2. Order Service atomically reserves each requested product in Redis using a Lua script.
3. Order Service checks and deducts the durable MySQL stock inside the order transaction.
4. The order transaction commits.
5. Order Controller synchronously calls Payment Service.
6. Payment Service creates/returns the Razorpay Payment Link.
7. Order Controller returns the checkout response to Angular, which redirects the browser to Razorpay.

Payment-link creation is still synchronous. Kafka is used only for payment-result and payment-link-closure events.

## Redis keys

For product `P100`:

- `inventory:stock:{P100}` — available Redis stock counter.
- `inventory:reservation:{P100}:<sha256-reservation-id>` — reservation status, quantity and counter epoch.
- `inventory:epoch:{P100}` — identifies the current generation of the stock counter.

The `{P100}` hash tag keeps all three keys in the same Redis Cluster hash slot.

## Lua operations

- `reserve-stock.lua`: initializes a missing stock counter from the MySQL snapshot, checks quantity, decrements stock, and records `RESERVED` atomically.
- `commit-stock.lua`: changes `RESERVED` to `COMMITTED` after MySQL records payment success. It does not decrement stock again.
- `release-stock.lua`: restores the Redis counter exactly once after MySQL restores stock. It compares the reservation epoch with the current counter epoch; if Redis metadata was lost or rebuilt, it invalidates the counter so it can be reloaded from MySQL rather than risking a duplicate increment.

Reservation IDs are deterministic from customer ID, checkout idempotency key, and product ID. Repeating the same checkout request therefore reuses the same Redis reservation.

## MySQL remains authoritative

Redis is the fast atomic reservation layer, but MySQL remains the durable inventory record. The Redis script uses a fast path when the stock counter and epoch already exist; it reads MySQL only when Redis needs a cold initialization. The Order Service still obtains a pessimistic product-row lock and checks the current MySQL stock before saving the order. This second check protects against a stale or rebuilt Redis counter.

A Redis reservation is compensated if the MySQL order transaction rolls back.

## Payment lifecycle

- Payment success: Order Service changes the order to `PAID`, then marks the Redis reservation `COMMITTED`.
- Confirmed payment-link creation failure: the existing `payment-link-failed` event restores MySQL and Redis stock.
- Payment-link expiry/cancellation: Payment Service now writes a `payment-link-closed` outbox event. Order Service restores stock and marks the order `PAYMENT_EXPIRED` or `PAYMENT_CANCELLED`.
- Unknown Razorpay create-link outcome: keep stock reserved while Payment Service is `NEEDS_RECONCILIATION`. The reconciliation job now releases inventory if it later finds an expired/cancelled link. If Razorpay cannot yet confirm whether a link exists, do not release stock.
- Customer cancellation: Order Service restores MySQL stock and releases the Redis reservation.

The Redis operations are idempotent. The database order status and processed-event table prevent stock from being restored twice.

## Product administration

Product stock is represented as whole units because `OrderItem.quantity` is an integer. Product creation/update validates whole-number stock. When an administrator changes product stock, Order Service deletes that product's Redis stock key after the MySQL transaction commits; the next reservation initializes it from MySQL.

## Operational notes

- Keep Redis persistence enabled for a real deployment. MySQL is still the source of truth.
- Do not apply an automatic TTL to the stock counter.
- A Redis counter can temporarily become conservative after Redis loses reservation metadata; the release script invalidates the counter so it can be rebuilt from MySQL.
- The MySQL row lock means successful purchases for one hot SKU still serialize at the database. Redis atomically rejects sold-out traffic before those requests need the MySQL row lock. A future high-scale design could move to a durable reservation state machine and reduce database locking further.
- The Payment Service's Debezium outbox routing must publish the new `payment-link-closed` event type as the `payment-link-closed` Kafka topic, just as it already routes `payment-successful` and `payment-link-failed`.


## Local verification

1. Set a product's MySQL `stock_available` to `10`.
2. Delete that product's Redis stock and epoch keys so the first checkout initializes them from MySQL:

   ```bash
   redis-cli DEL 'inventory:stock:{PRODUCT_UUID}' 'inventory:epoch:{PRODUCT_UUID}'
   ```

3. Place an order for quantity `7`. The order should be created, the synchronous Payment Service call should return a Razorpay URL, and Redis/MySQL available stock should both be `3`.
4. Attempt another order for quantity `4`. It should fail with HTTP `409` before calling Payment Service.
5. Force a DB rollback after Redis reservation (for example, submit a valid first product and a nonexistent second product). The Redis reservation should be compensated.
6. Test payment success: the order becomes `PAID`; stock stays deducted.
7. Test confirmed link-creation failure and payment-link expiry/cancellation: the order becomes terminal and stock is restored in both systems.
8. Deliver the same Kafka event twice. MySQL stock must be restored only once.

To inspect the stock counter:

```bash
redis-cli GET 'inventory:stock:{PRODUCT_UUID}'
```

To inspect a reservation, calculate its ID as SHA-256 of `CUSTOMER_UUID|IDEMPOTENCY_KEY|PRODUCT_UUID`, then run:

```bash
redis-cli HGETALL 'inventory:reservation:{PRODUCT_UUID}:SHA256_RESERVATION_ID'
```

## 100-request concurrent Lua test

The `scripts/test_redis_flash_sale.py` helper runs 100 concurrent Redis script
calls against a fresh test product key with stock initialized to 10. It loads
the exact reserve/commit/release scripts from `src/main/resources/script`.

On Windows PowerShell, from the `order-service` directory:

```powershell
py -m pip install redis
$env:REDIS_HOST = "localhost"
$env:REDIS_PORT = "6379"
py .\scripts\test_redis_flash_sale.py
```

Expected results:

- 10 successful reservations.
- 90 sold-out responses.
- Redis stock remains 0 after the 100 concurrent attempts.
- Repeating one successful reservation returns `2` and does not decrement stock again.
- Releasing that reservation twice restores exactly one unit.
- A committed reservation cannot be released.

This is a Redis/Lua concurrency test, not an end-to-end HTTP checkout test. It
intentionally bypasses MySQL and Razorpay so the Lua atomicity is measured in
isolation. For an end-to-end API load test, use distinct customer accounts and
authentication tokens; this Order Service locks a customer row during checkout,
so 100 requests authenticated as the same customer will serialize before they
reach the product reservation path.
