package mk.ukim.finki.notificationservice.messaging;

import jakarta.validation.Validator;
import mk.ukim.finki.notificationservice.model.ShipmentHistoryEntry;
import mk.ukim.finki.notificationservice.repository.ShipmentHistoryRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.converter.MessageConversionException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
public class ShipmentEventListener {

    private static final Logger LOG = LoggerFactory.getLogger(ShipmentEventListener.class);

    private final JsonMapper jsonMapper;
    private final Validator validator;
    private final ShipmentHistoryRepository historyRepository;

    public ShipmentEventListener(JsonMapper jsonMapper, Validator validator, ShipmentHistoryRepository historyRepository) {
        this.jsonMapper = jsonMapper;
        this.validator = validator;
        this.historyRepository = historyRepository;
    }

    @RabbitListener(queues = ShipmentRabbitConfiguration.QUEUE)
    public void receive(Message message) {
        ShipmentEvent event = parseEvent(message);
        if (historyRepository.existsByEventId(event.eventId())) {
            return;
        }

        ShipmentEvent.Payload payload = event.payload();
        try {
            historyRepository.saveAndFlush(new ShipmentHistoryEntry(
                    event.eventId(), event.trackingNumber(), payload.recipientName(), payload.email(),
                    payload.status(), payload.location(), event.occurredAt(), event.shipmentVersion()));
        } catch (DataIntegrityViolationException exception) {
            // A concurrent delivery can commit the same event after the first lookup.
            if (historyRepository.existsByEventId(event.eventId())) {
                return;
            }
            throw exception;
        }

        if (event.changesStatus()) {
            LOG.info("Simulated email for shipment {} with status {} (event {})",
                    event.trackingNumber(), payload.status(), event.eventId());
        }
    }

    private ShipmentEvent parseEvent(Message message) {
        ShipmentEvent event;
        try {
            event = jsonMapper.readValue(message.getBody(), ShipmentEvent.class);
        } catch (JacksonException exception) {
            throw new MessageConversionException("Invalid shipment event JSON");
        }

        if (event == null || !validator.validate(event).isEmpty()) {
            throw new MessageConversionException("Shipment event does not match the schemaVersion 1 contract");
        }
        return event;
    }
}
