package mk.ukim.finki.warehouseservice.config;

import org.springframework.amqp.core.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    public static final String EXCHANGE = "shipment.events";

    public static final String CUSTOMER_QUEUE =
            "shipment.customer.queue";

    public static final String NOTIFICATION_QUEUE =
            "shipment.notification.queue";

    public static final String CUSTOMER_KEY =
            "shipment.customer";

    public static final String NOTIFICATION_KEY =
            "shipment.notification";

    // Dead-letter redica — ista kako vo notification-service.
    // Bez ova dvata servisi ja deklariraat istata redica so razlicni
    // argumenti i RabbitMQ frla PRECONDITION_FAILED (406) konflikt.
    public static final String NOTIFICATION_DLQ =
            "shipment.notification.dlq";

    @Bean
    public Declarables shipmentTopology() {

        // nasocuva poraki preku routing key
        DirectExchange exchange =
                new DirectExchange(EXCHANGE, true, false);

        Queue customerQueue =
                new Queue(CUSTOMER_QUEUE, true);

        // ista deklaracija kako vo notification-service ShipmentRabbitConfiguration,
        // inaku dvata servisi se borat za ista redica so razlicni argumenti (406)
        Queue notificationQueue =
                QueueBuilder.durable(NOTIFICATION_QUEUE)
                        .deadLetterExchange("")
                        .deadLetterRoutingKey(NOTIFICATION_DLQ)
                        .build();

        Queue notificationDlq =
                QueueBuilder.durable(NOTIFICATION_DLQ).build();

        // gi grupira site rabbitmq deklaracii declrabales:
        return new Declarables(
                exchange,
                customerQueue,
                notificationQueue,
                notificationDlq,

                //bindingbuilder gi povrzuva exchange i queue
                BindingBuilder.bind(customerQueue)
                        .to(exchange).with(CUSTOMER_KEY),

                BindingBuilder.bind(notificationQueue)
                        .to(exchange).with(NOTIFICATION_KEY)
        );
    }
}