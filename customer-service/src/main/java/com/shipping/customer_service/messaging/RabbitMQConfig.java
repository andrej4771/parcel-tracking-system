package com.shipping.customer_service.messaging;

import org.springframework.amqp.core.*;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    @Bean
    public DirectExchange shipmentExchange() {
        return new DirectExchange("shipment.events");
    }

    @Bean
    public Queue customerQueue() {
        return new Queue("shipment.customer.queue", true);
    }

    @Bean
    public Binding binding(Queue customerQueue, DirectExchange shipmentExchange) {
        return BindingBuilder.bind(customerQueue).to(shipmentExchange).with("shipment.customer");
    }

    @Bean
    public Jackson2JsonMessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }
}