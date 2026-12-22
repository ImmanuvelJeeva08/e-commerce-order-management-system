# Payment-link closure event integration

`PaymentRecordService.markClosed` now writes `payment-link-closed` into the existing `payment_outbox` in the same transaction as the payment state change. Debezium's Outbox Event Router must route `event_type` to the topic name, so this event becomes Kafka topic `payment-link-closed`. The Order Service consumes it, updates order state/restores inventory, and writes its normalized customer notification event to `notification_outbox`.
