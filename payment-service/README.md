# Payment Service

Spring Boot payment microservice for the e-commerce project. It creates Razorpay Payment Links, receives signed webhook events, stores payment/outbox records, publishes payment events through Debezium/Kafka, and reconciles uncertain Payment Link creation outcomes.

## Local configuration

Copy `.env.example` values into your IDE Run Configuration. Use newly rotated Razorpay API and webhook secrets. Set the same `JWT_SECRET` in Order Service and Payment Service (at least 32 characters). Do not commit `.env` files or real secrets.

Important variables:
- `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, `RAZORPAY_WEBHOOK_SECRET`
- `PAYMENT_CALLBACK_URL` (public HTTPS callback URL for your current ngrok tunnel)
- `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`
- `KAFKA_BOOTSTRAP_SERVERS`
- `ORDER_SERVICE_BASE_URL`
- `JWT_SECRET`

## Run

Use Java 21 and Maven:

```bash
mvn spring-boot:run
```

Default port: `8082`.

## Public application endpoints

- `POST /api/payments/orders/{orderId}/link` — authenticated customer checkout orchestration from Order Service.
- `GET /api/payments/orders/{orderId}` — payment status lookup.
- Razorpay webhook endpoint is handled by `RazorpayWebhookController`; configure the exact path from that controller in the Razorpay Dashboard.

The Order Service is the browser-facing API. The Angular app should call Order Service for checkout and then redirect to the returned `payment.paymentUrl`.

## Amount contract

Order Service returns `totalAmount` as an INR `BigDecimal` (rupees) and includes `currency: INR`. Payment Service converts rupees to integer paise exactly once (`movePointRight(2)`); amounts with more than two decimal places are rejected. Razorpay API amounts and the Payment database remain in paise.

Razorpay's Payment Link browser callback is configured separately from the signed webhook. The default callback URL is `http://localhost:4200/payment-result`; set `PAYMENT_CALLBACK_URL` to the reachable frontend result route when testing through another device or a hosted frontend. Configure the signed webhook URL separately to `https://YOUR_PUBLIC_PAYMENT_SERVICE_HOST/api/payments/webhook`.
