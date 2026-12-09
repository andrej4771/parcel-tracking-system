# Testing the Notification Service

Two levels:

1. Unit tests – `./mvnw test`, no broker or Eureka needed.
2. End-to-end tests – live RabbitMQ, real events, checked via the HTTP API, the broker and the logs.

Last verified: **2026-12-08** with RabbitMQ 3.13.7 (podman), Spring Boot 4.0.10, OpenJDK 27, Linux — unit tests 2/2, e2e suite 15/15.

## 1. Prerequisites

- Java 17
- Docker or podman
- python3 (JSON parsing in the e2e script)
- Free ports: 5672, 15672 (RabbitMQ), 8761 (Eureka), 8083 (this service)

## 2. Unit tests

```bash
./mvnw test
```

Runs `ShipmentHistoryTest` with `eureka.client.enabled=false`, an in-memory H2 database and the RabbitMQ listener disabled. It checks:

- events are stored once per `eventId` (duplicate insert throws `DuplicateKeyException`)
- the history endpoint returns only `status`, `location`, `timestamp`, ordered by shipment version
- a replayed event produces exactly one simulated email log line
- an unsupported `schemaVersion` is rejected and the tracking number yields `[]`

## 3. Start the infrastructure

### RabbitMQ

Same container as the root README:

```bash
docker run -d --name rabbitmq --hostname rabbitmq \
  -p 127.0.0.1:5672:5672 \
  -p 127.0.0.1:15672:15672 \
  -v rabbitmq-data:/var/lib/rabbitmq \
  rabbitmq:4-management
```

If the container already exists:

```bash
docker start rabbitmq
```

Podman needs the fully-qualified image name:

```bash
podman run -d --name rabbitmq --hostname rabbitmq \
  -p 127.0.0.1:5672:5672 -p 127.0.0.1:15672:15672 \
  -v rabbitmq-data:/var/lib/rabbitmq \
  docker.io/library/rabbitmq:4-management
```

Verify it is ready:

```bash
docker exec rabbitmq rabbitmq-diagnostics -q ping
```

Management UI: http://localhost:15672 (`guest` / `guest`). If `curl` to `localhost:15672` resets the connection, use `curl -4 http://127.0.0.1:15672`.

### Eureka server

Open a new terminal from the repository root:

```bash
cd eureka-server
./mvnw spring-boot:run
```

Verify:

```bash
curl -s -o /dev/null -w "%{http_code}\n" http://localhost:8761/   # -> 200
```

## 4. Run the notification service

Open a new terminal from the repository root:

```bash
cd notification-service
./mvnw spring-boot:run > notification.log 2>&1 &
```

Log capture is needed for the simulated email checks. Confirm it registered with Eureka and declared the RabbitMQ topology:

```bash
curl -s http://localhost:8761/eureka/apps | grep -E "<name>|<status>"
# -> <name>NOTIFICATION-SERVICE</name> ... <status>UP</status>

curl -s -4 -u guest:guest http://127.0.0.1:15672/api/queues/%2F | grep -o '"name":"shipment[^"]*"'
# -> shipment.notification.dlq, shipment.notification.queue
```

The service declares exchange `shipment.events`, queue `shipment.notification.queue` (routing key `shipment.notification`, with dead-letter arguments) and `shipment.notification.dlq`.

## 5. Shared-broker topology

Resolved in code: warehouse-service declares `shipment.notification.queue` with the same dead-letter arguments as this service (plus the DLQ queue itself), so startup order does not matter. The background is kept below for older checkouts.

RabbitMQ rejects redeclaring a queue with different arguments (`PRECONDITION_FAILED`, 406). Before the warehouse fix, both services declared this queue differently, so with old code whoever started first broke the other.

### One-time migration for existing brokers

Queue arguments cannot be changed in place. A broker that still has the old no-args queue (e.g. with the persistent `rabbitmq-data` volume) keeps failing with 406 even after the code fix. Delete the stale queue once per broker — drain it first by starting notification-service:

```bash
curl -u guest:guest -X DELETE http://127.0.0.1:15672/api/queues/%2F/shipment.notification.queue
```

Dev shortcut: `docker rm -f rabbitmq && docker volume rm rabbitmq-data`, then re-create the container. The next service to connect recreates the queue with the correct arguments.

### Going forward

Any service that owns a queue defines its arguments; everyone else declares identically or not at all. `shipment.customer.queue` is still declared bare in warehouse — customer-service must follow the same rule or the conflict repeats for that queue.

## 6. Manual end-to-end scenarios

Publish a helper that pushes UTF-8 JSON through the management API as if it came from the warehouse service:

```bash
publish() {
  local b64
  b64=$(printf '%s' "$1" | base64 -w0)
  curl -s -4 -u guest:guest -H "content-type: application/json" \
    -X POST http://127.0.0.1:15672/api/exchanges/%2F/shipment.events/publish \
    -d "{\"properties\":{\"content_type\":\"application/json\",\"delivery_mode\":2},\"routing_key\":\"shipment.notification\",\"payload\":\"$b64\",\"payload_encoding\":\"base64\"}"
}
```

Scenarios 1–5 use tracking number `MK00001` (pick anything unique per run if you want a clean history):

### 6.1 Registration

```bash
publish '{
  "eventId": "'"$(cat /proc/sys/kernel/random/uuid)"'", "eventType": "ShipmentRegistered", "schemaVersion": 1,
  "trackingNumber": "MK00001", "shipmentVersion": 1, "occurredAt": "2026-12-08T10:00:00Z",
  "payload": {"status": "REGISTERED", "location": "Skopje", "createdAt": "2026-12-08T09:00:00Z",
    "changedFields": [], "recipientName": "Test Recipient", "email": "recipient@example.test"}}'
```

### 6.2 Status update

Same shape with `"eventType": "ShipmentTrackingUpdated"`, `"shipmentVersion": 2`, `"occurredAt": "2026-12-08T10:05:00Z"`, `"status": "IN_TRANSIT"` and `"changedFields": ["status"]`. Use a new `eventId`.

### 6.3 Location-only update

`"shipmentVersion": 3`, `"location": "Bitola"`, `"changedFields": ["location"]`, new `eventId`, `"occurredAt": "2026-12-08T10:10:00Z"`.

### 6.4 Duplicate replay

Publish the exact same JSON as 6.2 again (same `eventId`). It must be ignored.

### 6.5 Invalid schema version

Same shape but `"schemaVersion": 2`. The listener rejects it and the message is dead-lettered (no infinite redelivery).

### 6.6 Unknown tracking number

Query the history for a number that was never registered — expect `[]`.

### 6.7 Full-system flow via the warehouse API (optional)

Instead of hand-crafted messages, drive real events through the warehouse REST API (directly or through the API Gateway on `:8080`) — the same curls as the root README:

```bash
curl -s -X POST http://localhost:8082/api/warehouse/shipments \
  -H "Content-Type: application/json" \
  -d '{"recipientName": "Marko Markov", "address": "Centar, Skopje", "email": "marko@example.com", "location": "Skopje Warehouse"}'
# -> {"trackingNumber":"MK00001"}

curl -s -X PUT http://localhost:8082/api/warehouse/shipments/MK00001/tracking \
  -H "Content-Type: application/json" \
  -d '{"status": "IN_TRANSIT", "location": "Kumanovo"}'
```

Works in any startup order since the warehouse queue-declaration fix (see section 5).

### Expected outcomes

| # | Scenario | Expected result |
|---|----------|------------------|
| 1 | Registration | History entry stored, no email logged |
| 2 | Status update | History entry stored, one `Simulated email …` log line |
| 3 | Location-only update | History entry stored, no email |
| 4 | Duplicate replay | Ignored — no extra row, no extra email |
| 5 | `schemaVersion: 2` | Rejected → 1 message in `shipment.notification.dlq`, no row |
| 6 | Unknown tracking number | `GET …/history` returns `[]` |
| 7 | Warehouse-driven flow | Same as 1+2, but triggered by the real publisher |

### Verification commands

```bash
# History: 3 entries, ordered by shipment version, only status/location/timestamp
curl -s http://localhost:8083/internal/shipments/MK00001/history | python3 -m json.tool

# Unknown tracking number
curl -s http://localhost:8083/internal/shipments/UNKNOWN999/history   # -> []

# Exactly one simulated email (the replay must not re-send)
grep -c "Simulated email" notification.log   # -> 1

# Main queue drained, DLQ holds the invalid message
curl -s -4 -u guest:guest http://127.0.0.1:15672/api/queues/%2F/shipment.notification.queue | grep -o '"messages":[0-9]*'
curl -s -4 -u guest:guest http://127.0.0.1:15672/api/queues/%2F/shipment.notification.dlq | grep -o '"messages":[0-9]*'

# Persistence: file-backed H2
ls -l data/notification-db.mv.db
```

Expected history response:

```json
[
  {"status": "REGISTERED",  "location": "Skopje", "timestamp": "2026-12-08T10:00:00Z"},
  {"status": "IN_TRANSIT",  "location": "Skopje", "timestamp": "2026-12-08T10:05:00Z"},
  {"status": "IN_TRANSIT",  "location": "Bitola", "timestamp": "2026-12-08T10:10:00Z"}
]
```

## 7. Automated e2e script

`scripts/e2e-test.sh` runs scenarios 6.1–6.6 unattended: it generates a unique tracking number, publishes the five events, waits for the consumer, then checks the history ordering, idempotency, DLQ routing, queue draining, unknown-number handling and H2 persistence.

Requires only RabbitMQ and the service running (sections 3–4), in any startup order:

```bash
./scripts/e2e-test.sh
```

Sample output:

```text
PASS: T1 registration published to exchange
PASS: T2 status-update published
PASS: T3 location-update published
PASS: T4 duplicate replay published
PASS: T5 invalid-schema published
PASS: T6 history has 3 entries (dup collapsed)
PASS: T6a first entry status REGISTERED/Skopje
PASS: T6b second entry IN_TRANSIT/Skopje v2
PASS: T6c third entry IN_TRANSIT/Bitola v3
PASS: T6d ordering by version not arrival
PASS: T6e bad event not in history
PASS: T7 unknown tracking -> []
PASS: T8 main queue empty
PASS: T8b DLQ received the invalid event (>=1)
PASS: T9 H2 db file exists

================ RESULTS: PASS=15 FAIL=0 ================
```

The script exits with the number of failures, so it is CI-friendly (`exit 0` on success).

## 8. Notes

- H2 is file-backed and both queues are durable — rows and DLQ messages survive restarts. Delete `data/notification-db*` and/or purge the queues via the management UI for a fresh baseline.
- DLQ message count accumulates across runs; the script asserts `>= 1`. Purge `shipment.notification.dlq` for an exact count.
- Podman needs fully-qualified image names when no registries alias config exists.
- Some setups reset proxied connections to `localhost:15672`; use `curl -4` and `127.0.0.1`.
- RabbitMQ must be reachable before the service starts (the listener and topology declaration happen at boot).

## 9. Cleanup

```bash
# Stop the Spring Boot apps (Ctrl+C if in the foreground), then:
docker stop rabbitmq          # container kept, reuse with `docker start rabbitmq`
# or remove it entirely:
docker rm rabbitmq
```
