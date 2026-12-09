# Notification and History Service

Consumes shipment events from RabbitMQ, stores history in H2, and serves it over HTTP. Registers with Eureka as `notification-service` on port `8083`.

## Prerequisites

- Java 17
- RabbitMQ running (see the root README)
- Eureka Server running (see the root README)

## Running the service

Open a new terminal from the repository root:

```bash
cd notification-service
./mvnw spring-boot:run
```

History is stored in `./data/notification-db.mv.db`.

## RabbitMQ contract

Publish UTF-8 JSON with content type `application/json` to the direct exchange `shipment.events` with routing key `shipment.notification`. The service declares `shipment.notification.queue`, its binding, and `shipment.notification.dlq`.

Example tracking update:

```json
{
  "eventId": "c45b80d8-5c7a-4e76-9e6f-15e7a0313e21",
  "eventType": "ShipmentTrackingUpdated",
  "schemaVersion": 1,
  "trackingNumber": "MK00001",
  "shipmentVersion": 2,
  "occurredAt": "2026-11-25T11:30:00Z",
  "payload": {
    "status": "IN_TRANSIT",
    "location": "Скопје",
    "createdAt": "2026-11-25T09:00:00Z",
    "changedFields": ["status", "location"],
    "recipientName": "Тест Примач",
    "email": "recipient@example.test"
  }
}
```

For a registration event use `ShipmentRegistered`, a new `eventId`, shipment version `1`, and an empty `changedFields` array. Replaying the same `eventId` is ignored.

If the team's broker provisions the exchange, binding, and queue itself, set `NOTIFICATION_RABBITMQ_DECLARE_TOPOLOGY=false` before starting the service.

## History API

```bash
curl http://localhost:8083/internal/shipments/MK00001/history
```

Customer Service resolves `notification-service` through Eureka to call the same path. The response is a list of `status`, `location`, and `timestamp` values ordered by shipment version. An unknown tracking number returns `[]`.

## Testing

Run the unit tests:

```bash
./mvnw test
```

For end-to-end tests with a live RabbitMQ broker, see [TESTING.md](TESTING.md). It includes the automated suite `scripts/e2e-test.sh` (15 checks) and notes on sharing the broker with warehouse-service.
