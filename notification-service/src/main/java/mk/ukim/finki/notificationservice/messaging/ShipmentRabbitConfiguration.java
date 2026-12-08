package mk.ukim.finki.notificationservice.messaging;

import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "notification.rabbitmq.declare-topology", havingValue = "true", matchIfMissing = true)
class ShipmentRabbitConfiguration {

    static final String QUEUE = "shipment.notification.queue";
    private static final String EXCHANGE = "shipment.events";
    private static final String ROUTING_KEY = "shipment.notification";
    private static final String DEAD_LETTER_QUEUE = "shipment.notification.dlq";

    @Bean
    Declarables notificationTopology() {
        DirectExchange exchange = new DirectExchange(EXCHANGE);
        Queue queue = QueueBuilder.durable(QUEUE)
                .deadLetterExchange("")
                .deadLetterRoutingKey(DEAD_LETTER_QUEUE)
                .build();
        Queue deadLetterQueue = QueueBuilder.durable(DEAD_LETTER_QUEUE).build();

        return new Declarables(queue, deadLetterQueue, exchange,
                BindingBuilder.bind(queue).to(exchange).with(ROUTING_KEY));
    }
}
