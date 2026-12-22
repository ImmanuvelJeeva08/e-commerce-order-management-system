# Notification integration changes in Order Service

- Registration, order placement, order confirmation, customer cancellation, payment failure, payment-link expiry and payment-link cancellation create `notification_outbox` rows in the same MySQL transaction as the business change.
- `NotificationOutboxPublisher` publishes JSON strings to Kafka topic `notification-events` and marks rows published after Kafka acknowledges.
- Notification Service consumes this normalized event. It does not consume Payment Service's raw payment topics directly; Order Service converts those payment events into customer-facing notifications only after its own order state transition succeeds.
- Kafka delivery is at-least-once. Notification Service uses a unique `(event_id, channel)` key for deduplication.
- Set `spring.kafka.producer.value-serializer` to StringSerializer for the Order Service publisher. Existing PaymentSucceeded consumer has its own consumer deserializer configuration.
