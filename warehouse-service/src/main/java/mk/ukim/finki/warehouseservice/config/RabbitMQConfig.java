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

    @Bean
    public Declarables shipmentTopology() {

        // nasocuva poraki preku routing key
        DirectExchange exchange =
                new DirectExchange(EXCHANGE, true, false);

        Queue customerQueue =
                new Queue(CUSTOMER_QUEUE, true);

        Queue notificationQueue =
                new Queue(NOTIFICATION_QUEUE, true);

        // gi grupira site rabbitmq deklaracii declrabales:
        return new Declarables(
                exchange,
                customerQueue,
                notificationQueue,

                //bindingbuilder gi povrzuva exchange i queue
                BindingBuilder.bind(customerQueue)
                        .to(exchange).with(CUSTOMER_KEY),

                BindingBuilder.bind(notificationQueue)
                        .to(exchange).with(NOTIFICATION_KEY)
        );
    }
}