# What changed in this order-service (for the Angular UI and product images)

Everything below was added on top of the code you sent. Nothing was removed from your architecture
(Kafka, Redis, Debezium, idempotent checkout, payment service). I could not run MySQL / Redis / Kafka here,
so the Java was checked with the JDK parser (no syntax errors in all 91 source files) and the image-type
detector was run against real PNG / JPEG / WebP / GIF / SVG files, but the whole service was **not started**.
Run `./gradlew test` and start it once before the interview.

## New endpoints

| Method | Path | Who | Purpose |
|---|---|---|---|
| GET | `/api/product?q=&sort=&page=&size=` | public | `q` = name contains, `sort` = `name`, `price`, `dateCreated`, `dateModified` + `,asc/desc`. Deleted products are hidden |
| DELETE | `/api/product/delete/{uuid}` | ADMIN | Soft delete (old orders keep their product) |
| POST | `/api/product/{uuid}/image` | ADMIN | Upload or replace the image. `multipart/form-data`, field `file`, JPEG / PNG / WebP, max 5 MB |
| GET | `/api/product/{uuid}/image` | public | Streams the image (so a plain `<img src>` works), cached for a year; the URL carries `?v=` so replacing the image busts the cache |
| DELETE | `/api/product/{uuid}/image` | ADMIN | Remove the image |
| POST | `/api/orders/pay/{orderId}` | CUSTOMER | Re-opens the Razorpay page for an order that is still `PENDING_PAYMENT` (so the browser never calls the payment service directly) |
| GET | `/admin/orders?status=PAID&page=&size=` | ADMIN | Existing endpoint, new optional `status` filter |
| GET | `/admin/dashboard` | ADMIN | Existing endpoint, now also returns `lowStockProducts` and `ordersByStatus` |

`ProductResponse` has a new last field `imageUrl` (relative URL or `null`).

## How images are stored

- Bytes go to disk through the `ProductImageStorage` interface (`LocalProductImageStorage`, folder
  `app.storage.product-images-dir`, default `./uploads/product-images`, ignored by Git). The database stores only the generated file name
  and content type (`product.image_file_name`, `image_content_type`; Hibernate `ddl-auto=update` adds the columns).
- File names are generated (UUID), never taken from the upload, and every path is checked to stay inside the folder.
- The type is detected from the file's first bytes (`ImageTypeDetector`), not from the file name or the `Content-Type` header.
  SVG is rejected on purpose (it can carry scripts).
- Replace / remove deletes the old file only after the DB transaction commits; a rolled-back upload deletes the new file.
- To move to S3 or Azure Blob, add one more `ProductImageStorage` implementation. Nothing else changes.

## Bugs fixed while I was in there

| Where | Problem | Fix |
|---|---|---|
| `CopyFields` | `UserResponse` is `(uuid, name, email, mobileNumber)` but was built as `(name, email, mobile, uuid)`; every field in `/api/customer/get` and the register response was shifted | Correct order |
| `InventoryServiceImpl.updateProduct` | `name` was in the ignore list (a name could never be edited) | Ignore `uuid`, `dateCreated`, `dateModified` instead |
| `GlobalExceptionHandler` | The 404 handler's parameter was typed `UserNotFoundException`, so missing products / orders / addresses could not be bound to it and became 500. `InsufficientStockException`, `IllegalArgumentException` (e.g. missing Idempotency-Key) and duplicate e-mail (`DataIntegrityViolationException`) also became 500 | 404, 409, 400, 409 respectively, plus 400/413 for bad or oversized images |
| `OrderController.placeOrder` | The `customerId` in the body was trusted, so any customer could place an order as another customer | Must equal the signed-in customer, otherwise 403 |
| `UserController` | `get / update / delete / update-address` by uuid had no ownership check: any signed-in user could read or delete any account | Caller must own the uuid; `/api/customer/**` is CUSTOMER-only |
| `OrderServiceImpl.cancelOrder` | `@Cacheable` on a cancel action (a second cancel returned the cached result); PAID and PAYMENT_FAILED orders could be cancelled, which restores stock a second time | No cache; only `CREATED` / `PENDING_PAYMENT` can be cancelled (409 otherwise) |
| Product cache | `GET /api/product/get/{id}` is cached in Redis for 10 minutes including `stockAvailable`, so stock stayed stale after orders / cancellations | `ProductCacheEvictor` drops the entries after the transaction commits |
| `createOrder` | Could order a product that was deleted | Treated as not found |

## Configuration added

`application.properties`: `app.storage.product-images-dir`, multipart limits (5 MB), `app.cors.allowed-origins`
(env `CORS_ALLOWED_ORIGINS`, default `http://localhost:4200`), `hibernate.default_batch_fetch_size=50`.

## Not changed, but you should know

- `application.properties` still has a default DB password and the JWT secret in plain text
  (`security.jwt.secret=...`, while the README says `JWT_SECRET`). Read both from environment variables and rotate them
  before the code goes to GitHub or an interviewer. The payment service `application.yml` also has Razorpay defaults and a hard-coded
  ngrok `callback-url`; set it to `${PAYMENT_CALLBACK_URL:http://localhost:4200/payment-result}`.
- Cancelling an order does not close its Razorpay payment link, so a customer who pays the old link after cancelling
  would be charged for an order that cannot become PAID. Closing the link on cancel is the follow-up.
- The JWT has no user id; the UI reads it from `GET /api/customer/me` after login.
