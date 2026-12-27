# E-Commerce Notification Microservice

Java 17, Spring Boot 4.1.1, Gradle, Kafka, MySQL. Runs on port 8084.

## Events consumed

The service consumes one normalized Kafka topic: `notification-events`. The Order Service publishes registration and order lifecycle events from its transactional outbox. Payment Service's raw events (`payment-successful`, `payment-link-failed`, `payment-link-closed`) are first processed by Order Service; only after the order state transition commits does Order Service enqueue the corresponding customer notification. This keeps recipient PII and the authoritative order status in one event contract.

Supported event types:

- `REGISTRATION_COMPLETED`
- `ORDER_PLACED`
- `ORDER_CONFIRMED`
- `ORDER_CANCELLED`
- `PAYMENT_FAILED`
- `PAYMENT_LINK_EXPIRED`
- `PAYMENT_LINK_CANCELLED`

## Delivery design

1. Kafka listener parses event and inserts one delivery row per available channel.
2. Unique constraint `(event_id, channel)` deduplicates Kafka redelivery.
3. Scheduled worker sends email and SMS independently.
4. Failed attempts are retried with exponential backoff (30s up to 1h), max 6 attempts; after that they remain `FAILED` for inspection/manual replay.
5. Delivery status is `SENT`, `SIMULATED`, `PENDING`, `PROCESSING`, or `FAILED`.

The local default is `console` for both providers. This deliberately logs messages instead of pretending an email/SMS was sent. Set provider environment variables to activate real delivery.

## Free provider setup

### Email - Resend

Free plan currently advertises 3,000 emails/month with a 100/day cap. Create an API key, verify a sending domain, then set:

- `EMAIL_PROVIDER=resend`
- `RESEND_API_KEY=...`
- `RESEND_FROM=Store Notifications <notifications@your-verified-domain.com>`

### SMS - Twilio trial

Twilio trial provides limited free trial units but is temporary and restricted (trial expires after 30 days; recipient verification, geography and approved-template restrictions apply). Set:

- `SMS_PROVIDER=twilio`
- `TWILIO_ACCOUNT_SID=...`
- `TWILIO_AUTH_TOKEN=...`
- `TWILIO_FROM_NUMBER=...`

For India, do not assume a generic Twilio trial can send production application SMS. TRAI requires Principal Entity registration, registered header and registered content template for covered business/service/bulk communications. Confirm the chosen Indian telecom provider's DLT onboarding and route before production use. Provider trial limits and local compliance may prevent free delivery to arbitrary Indian numbers.

## Run

1. Create/start MySQL and Kafka.
2. Set `NOTIFICATION_DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `KAFKA_BOOTSTRAP_SERVERS`.
3. From this folder: `./gradlew bootRun` (Windows: `gradlew.bat bootRun`).
4. Health: `GET http://localhost:8084/actuator/health`.
5. Info: `GET http://localhost:8084/internal/notifications/info`.

The Order Service needs its updated files from the sibling `order-service` folder in the bundle. Set the same Kafka bootstrap server in both services. The Order Service publisher sends string-serialized JSON to `notification-events`.

## Important operational notes

- Kafka is at-least-once. The DB unique constraint makes ingestion idempotent. External provider calls can still have an ambiguous timeout after provider acceptance; exactly-once delivery to email/SMS is not generally possible. Store provider IDs and reconcile provider webhooks/logs where available.
- Protect PII in logs and database; use TLS, secret manager/environment variables, retention policy and access controls before production.
- Use Flyway/Liquibase instead of `ddl-auto=update` in production.
- Add a secured admin endpoint or SQL runbook to requeue `FAILED` rows; never expose arbitrary notification sends publicly.
