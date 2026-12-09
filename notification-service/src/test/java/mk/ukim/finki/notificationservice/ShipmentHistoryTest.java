package mk.ukim.finki.notificationservice;

import mk.ukim.finki.notificationservice.messaging.ShipmentEventListener;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.system.CapturedOutput;
import org.springframework.boot.test.system.OutputCaptureExtension;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.json.JsonMapper;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT, properties = {
        "spring.datasource.url=jdbc:h2:mem:notification-test",
        "eureka.client.enabled=false",
        "spring.rabbitmq.listener.simple.auto-startup=false",
        "notification.rabbitmq.declare-topology=false"
})
@ExtendWith(OutputCaptureExtension.class)
class ShipmentHistoryTest {

    @Autowired
    private ShipmentEventListener listener;
    @Autowired
    private JsonMapper jsonMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @LocalServerPort
    private int port;

    @Test
    void storesEventsByIdAndReturnsOnlyHistoryFieldsInVersionOrder(CapturedOutput output)
            throws IOException, InterruptedException {
        String trackingNumber = "МК00001";
        String registration = event(UUID.randomUUID(), "ShipmentRegistered", trackingNumber, 1,
                "REGISTERED", "Скопје", "[]");
        String locationUpdate = event(UUID.randomUUID(), "ShipmentTrackingUpdated", trackingNumber, 3,
                "IN_TRANSIT", "Битола", "[\"location\"]");
        UUID statusEventId = UUID.randomUUID();
        String statusUpdate = event(statusEventId, "ShipmentTrackingUpdated", trackingNumber, 2,
                "IN_TRANSIT", "Скопје", "[\"status\"]");

        deliver(registration);
        deliver(locationUpdate);
        deliver(statusUpdate);
        deliver(statusUpdate);

        HttpResponse<String> response = history(trackingNumber);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(jsonMapper.readTree(response.body())).isEqualTo(jsonMapper.readTree("""
                [
                  {"status":"REGISTERED","location":"Скопје","timestamp":"2026-11-25T11:01:00Z"},
                  {"status":"IN_TRANSIT","location":"Скопје","timestamp":"2026-11-25T11:02:00Z"},
                  {"status":"IN_TRANSIT","location":"Битола","timestamp":"2026-11-25T11:03:00Z"}
                ]
                """));
        assertThat(output.getOut()).containsOnlyOnce("Simulated email for shipment " + trackingNumber);
        assertThat(jdbcTemplate.queryForMap(
                "select recipient_name, email from shipment_history where event_id = ?", statusEventId))
                .containsEntry("RECIPIENT_NAME", "Тест Примач")
                .containsEntry("EMAIL", "recipient@example.test");

        assertThatThrownBy(() -> jdbcTemplate.update("""
                insert into shipment_history
                    (event_id, tracking_number, recipient_name, email, status, location, event_timestamp, shipment_version)
                select event_id, tracking_number, recipient_name, email, status, location, event_timestamp, shipment_version
                from shipment_history where event_id = ?
                """, statusEventId)).isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void rejectsUnsupportedSchemaAndReturnsAnEmptyHistory() throws IOException, InterruptedException {
        String trackingNumber = "МК99999";
        String unsupported = event(UUID.randomUUID(), "ShipmentRegistered", trackingNumber, 1,
                "REGISTERED", "Скопје", "[]").replace("\"schemaVersion\": 1", "\"schemaVersion\": 2");

        assertThatThrownBy(() -> deliver(unsupported)).isInstanceOf(MessageConversionException.class);

        HttpResponse<String> response = history(trackingNumber);
        assertThat(response.statusCode()).isEqualTo(200);
        assertThat(response.body()).isEqualTo("[]");
    }

    private HttpResponse<String> history(String trackingNumber) throws IOException, InterruptedException {
        String path = "/internal/shipments/" + URLEncoder.encode(trackingNumber, StandardCharsets.UTF_8) + "/history";
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://localhost:" + port + path)).build();
        return HttpClient.newHttpClient().send(request, HttpResponse.BodyHandlers.ofString());
    }

    private void deliver(String json) {
        listener.receive(new Message(json.getBytes(StandardCharsets.UTF_8)));
    }

    private String event(UUID eventId, String eventType, String trackingNumber, int shipmentVersion,
                         String status, String location, String changedFields) {
        return """
                {
                  "eventId": "%s",
                  "eventType": "%s",
                  "schemaVersion": 1,
                  "trackingNumber": "%s",
                  "shipmentVersion": %d,
                  "occurredAt": "2026-11-25T11:0%d:00Z",
                  "payload": {
                    "status": "%s",
                    "location": "%s",
                    "createdAt": "2026-11-25T09:00:00Z",
                    "changedFields": %s,
                    "recipientName": "Тест Примач",
                    "email": "recipient@example.test"
                  }
                }
                """.formatted(eventId, eventType, trackingNumber, shipmentVersion,
                shipmentVersion, status, location, changedFields);
    }
}
