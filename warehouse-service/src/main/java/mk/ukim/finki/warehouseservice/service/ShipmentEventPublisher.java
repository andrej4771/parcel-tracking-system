package mk.ukim.finki.warehouseservice.service;

import mk.ukim.finki.warehouseservice.config.RabbitMQConfig;
import mk.ukim.finki.warehouseservice.dto.*;
import mk.ukim.finki.warehouseservice.model.Shipment;

import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Service;

import tools.jackson.databind.json.JsonMapper;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class ShipmentEventPublisher {

    //ispraka asinhroni poraki do rabbitmq (amqp)

    //RabbitMQ не прима директно Java објекти. 
    //Тој пренесува пораки чие тело е составено од бајти.
    //Затоа го претвораме нашиот Java објект во JSON, 
    // претставен како низа од бајти.
    private final RabbitTemplate rabbitTemplate;

    //gi pretvora java objektite vo json
    private final JsonMapper jsonMapper;




    public ShipmentEventPublisher(
            RabbitTemplate rabbitTemplate,
            JsonMapper jsonMapper) {

        this.rabbitTemplate = rabbitTemplate;
        this.jsonMapper = jsonMapper;
    }




    public void publish(Shipment shipment,
                        String eventType,
                        List<String> changedFields) {

        // uuuid to random uuid generira unikaten eventID
        String eventId = UUID.randomUUID().toString();
        String occurredAt = Instant.now().toString();


        CustomerPayload customerPayload = new CustomerPayload(
                shipment.getStatus(),
                shipment.getLocation(),
                shipment.getCreatedAt().toString(),
                changedFields
        );

        NotificationPayload notificationPayload =
                new NotificationPayload(
                        shipment.getStatus(),
                        shipment.getLocation(),
                        shipment.getCreatedAt().toString(),
                        changedFields,
                        shipment.getRecipientName(),
                        shipment.getEmail()
                );

        ShipmentEvent<CustomerPayload> customerEvent =
                new ShipmentEvent<>(
                        eventId,
                        eventType,
                        1,
                        shipment.getTrackingNumber(),
                        shipment.getShipmentVersion(),
                        occurredAt,
                        customerPayload
                );

        ShipmentEvent<NotificationPayload> notificationEvent =
                new ShipmentEvent<>(
                        eventId,
                        eventType,
                        1,
                        shipment.getTrackingNumber(),
                        shipment.getShipmentVersion(),
                        occurredAt,
                        notificationPayload
                );

        send(RabbitMQConfig.CUSTOMER_KEY, customerEvent);
        send(RabbitMQConfig.NOTIFICATION_KEY, notificationEvent);
    }

    private void send(String routingKey, ShipmentEvent<?> event) {

        byte[] body = jsonMapper.writeValueAsBytes(event);

        MessageProperties properties = new MessageProperties();

        //Ова се метаподатоци за пораката.
        properties.setContentType("application/json");
        properties.setContentEncoding("UTF-8");
        properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);

        Message message = new Message(body, properties);

        //tuka finally se isprakja porakata do RabbitMQ
        rabbitTemplate.send(
                RabbitMQConfig.EXCHANGE,
                routingKey,
                message
        );
    }
}

//Warehouse не мора да знае на која IP адреса се Customer и Notification Service. 
//Не мора ни да бидат моментално активни за брокерот да ја прими пораката.