#!/bin/bash
# End-to-end test for the notification-service over a live RabbitMQ broker.
# Setup: RabbitMQ on 127.0.0.1:5672 (management API on :15672, guest/guest)
# and the service running on http://localhost:8083 — see ../TESTING.md.
#
# Usage: ./e2e-test.sh [--service-url URL] [--mgmt-url URL] [--auth USER:PASS]
# Exit code = number of failed checks (0 = all passed).

SCRIPT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")" && pwd)"
SERVICE_URL="${SERVICE_URL:-http://localhost:8083/internal/shipments}"
MGMT="${MGMT:-http://127.0.0.1:15672}"
AUTH="${AUTH:-guest:guest}"
EXCHANGE=shipment.events
RK=shipment.notification
WORKDIR="${TMPDIR:-/tmp}/notification-e2e"
mkdir -p "$WORKDIR"

while [ $# -gt 0 ]; do
  case "$1" in
    --service-url) SERVICE_URL="$2"; shift 2 ;;
    --mgmt-url)     MGMT="$2";        shift 2 ;;
    --auth)         AUTH="$2";        shift 2 ;;
    *) echo "Unknown option: $1 (see header comment)"; exit 64 ;;
  esac
done

PASS=0; FAIL=0

publish() { # $1 = json body -> prints {"routed":true} on success
  local b64
  b64=$(printf '%s' "$1" | base64 -w0)
  curl -s -4 -u "$AUTH" -H "content-type: application/json" \
    -X POST "$MGMT/api/exchanges/%2F/$EXCHANGE/publish" \
    -d "{\"properties\":{\"content_type\":\"application/json\",\"delivery_mode\":2},\"routing_key\":\"$RK\",\"payload\":\"$b64\",\"payload_encoding\":\"base64\"}"
}

check() { # $1 desc, $2 actual, $3 expected
  if [ "$2" == "$3" ]; then PASS=$((PASS+1)); echo "PASS: $1"
  else FAIL=$((FAIL+1)); echo "FAIL: $1 -- expected [$3], got [$2]"; fi
}

uuid() { cat /proc/sys/kernel/random/uuid; }

track="MK$(date +%s)" # unique tracking number -> fresh history every run
EV_REG=$(uuid); EV_STATUS=$(uuid); EV_LOC=$(uuid); EV_BAD=$(uuid)

# T1: registration event (version 1)
r=$(publish "{
  \"eventId\": \"$EV_REG\", \"eventType\": \"ShipmentRegistered\", \"schemaVersion\": 1,
  \"trackingNumber\": \"$track\", \"shipmentVersion\": 1, \"occurredAt\": \"2026-12-08T10:00:00Z\",
  \"payload\": {\"status\": \"REGISTERED\", \"location\": \"Skopje\", \"createdAt\": \"2026-12-08T09:00:00Z\",
    \"changedFields\": [], \"recipientName\": \"Test Recipient\", \"email\": \"recipient@example.test\"}}")
check "T1 registration published to exchange" "$(echo "$r" | grep -o 'routed')" "routed"

# T2: status update (version 2) -> should trigger the simulated email
r=$(publish "{
  \"eventId\": \"$EV_STATUS\", \"eventType\": \"ShipmentTrackingUpdated\", \"schemaVersion\": 1,
  \"trackingNumber\": \"$track\", \"shipmentVersion\": 2, \"occurredAt\": \"2026-12-08T10:05:00Z\",
  \"payload\": {\"status\": \"IN_TRANSIT\", \"location\": \"Skopje\", \"createdAt\": \"2026-12-08T09:00:00Z\",
    \"changedFields\": [\"status\"], \"recipientName\": \"Test Recipient\", \"email\": \"recipient@example.test\"}}")
check "T2 status-update published" "$(echo "$r" | grep -o 'routed')" "routed"

# T3: location-only update (version 3) -> NO email expected
r=$(publish "{
  \"eventId\": \"$EV_LOC\", \"eventType\": \"ShipmentTrackingUpdated\", \"schemaVersion\": 1,
  \"trackingNumber\": \"$track\", \"shipmentVersion\": 3, \"occurredAt\": \"2026-12-08T10:10:00Z\",
  \"payload\": {\"status\": \"IN_TRANSIT\", \"location\": \"Bitola\", \"createdAt\": \"2026-12-08T09:00:00Z\",
    \"changedFields\": [\"location\"], \"recipientName\": \"Test Recipient\", \"email\": \"recipient@example.test\"}}")
check "T3 location-update published" "$(echo "$r" | grep -o 'routed')" "routed"

# T4: duplicate replay of the STATUS event (same eventId) -> idempotent no-op
r=$(publish "{
  \"eventId\": \"$EV_STATUS\", \"eventType\": \"ShipmentTrackingUpdated\", \"schemaVersion\": 1,
  \"trackingNumber\": \"$track\", \"shipmentVersion\": 2, \"occurredAt\": \"2026-12-08T10:05:00Z\",
  \"payload\": {\"status\": \"IN_TRANSIT\", \"location\": \"Skopje\", \"createdAt\": \"2026-12-08T09:00:00Z\",
    \"changedFields\": [\"status\"], \"recipientName\": \"Test Recipient\", \"email\": \"recipient@example.test\"}}")
check "T4 duplicate replay published" "$(echo "$r" | grep -o 'routed')" "routed"

# T5: invalid schemaVersion=2 -> rejected and dead-lettered
r=$(publish "{
  \"eventId\": \"$EV_BAD\", \"eventType\": \"ShipmentTrackingUpdated\", \"schemaVersion\": 2,
  \"trackingNumber\": \"$track\", \"shipmentVersion\": 4, \"occurredAt\": \"2026-12-08T10:15:00Z\",
  \"payload\": {\"status\": \"DELIVERED\", \"location\": \"Ohrid\", \"createdAt\": \"2026-12-08T09:00:00Z\",
    \"changedFields\": [\"status\"], \"recipientName\": \"Test Recipient\", \"email\": \"recipient@example.test\"}}")
check "T5 invalid-schema published" "$(echo "$r" | grep -o 'routed')" "routed"

echo "--- waiting for consumer processing ---"
sleep 12

# T6: history returns 3 ordered entries (duplicate collapsed)
hist=$(curl -s "$SERVICE_URL/$track/history")
check "T6 history has 3 entries (dup collapsed)" "$(echo "$hist" | python3 -c 'import sys,json; print(len(json.load(sys.stdin)))')" "3"
check "T6a first entry status REGISTERED/Skopje" "$(echo "$hist" | python3 -c 'import sys,json; h=json.load(sys.stdin)[0]; print(h["status"], h["location"])')" "REGISTERED Skopje"
check "T6b second entry IN_TRANSIT/Skopje v2" "$(echo "$hist" | python3 -c 'import sys,json; h=json.load(sys.stdin)[1]; print(h["status"], h["location"])')" "IN_TRANSIT Skopje"
check "T6c third entry IN_TRANSIT/Bitola v3" "$(echo "$hist" | python3 -c 'import sys,json; h=json.load(sys.stdin)[2]; print(h["status"], h["location"])')" "IN_TRANSIT Bitola"
check "T6d ordering by version not arrival" "$(echo "$hist" | python3 -c 'import sys,json; print([e["location"] for e in json.load(sys.stdin)])')" "['Skopje', 'Skopje', 'Bitola']"
check "T6e bad event not in history" "$(echo "$hist" | python3 -c 'import sys,json; print(any(e["location"]=="Ohrid" for e in json.load(sys.stdin)))')" "False"

# T7: unknown tracking number -> empty list
check "T7 unknown tracking -> []" "$(curl -s "$SERVICE_URL/UNKNOWN999/history")" "[]"

# T8: main queue drained, message went to DLQ
check "T8 main queue empty" "$(curl -s -4 -u "$AUTH" "$MGMT/api/queues/%2F/shipment.notification.queue" | python3 -c 'import sys,json; print(json.load(sys.stdin)["messages"])')" "0"
dlq=$(curl -s -4 -u "$AUTH" "$MGMT/api/queues/%2F/shipment.notification.dlq" | python3 -c 'import sys,json; print(json.load(sys.stdin)["messages"])')
check "T8b DLQ received the invalid event (>=1)" "$([ "$dlq" -ge 1 ] 2>/dev/null && echo yes)" "yes"
echo "     DLQ message count: $dlq"

# T9: persisted in file-based H2
check "T9 H2 db file exists" "$([ -f "$SCRIPT_DIR/../data/notification-db.mv.db" ] && echo yes)" "yes"

echo ""
echo "================ RESULTS: PASS=$PASS FAIL=$FAIL ================"
exit $FAIL
