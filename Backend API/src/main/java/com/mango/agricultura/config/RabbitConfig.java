package com.mango.agricultura.config;

import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.ArrayList;
import java.util.List;

/**
 * Topología RabbitMQ (BR-M01..BR-M05).
 *
 *  - Exchange topic principal: agrocorp.eventos
 *  - Dead letter exchange: agrocorp.dlx
 *  - Seis colas durables, cada una con su DLQ q.dlq.<nombre>
 *  - Mensajes persistentes, publisher confirms y returns.
 *
 * Los reintentos con backoff (5 s, 30 s, 5 min) se implementan con colas TTL
 * y DLX, sin depender del plugin delayed-message-exchange (BR-M06).
 */
@Configuration
@RequiredArgsConstructor
public class RabbitConfig {

    private final RabbitPropertiesCustom properties;

    @Bean
    public TopicExchange agrocorpExchange() {
        return new TopicExchange(properties.getExchange(), true, false);
    }

    @Bean
    public DirectExchange agrocorpDlx() {
        return new DirectExchange(properties.getDlx(), true, false);
    }

    @Bean
    public MessageConverter rabbitMessageConverter() {
        return new JacksonJsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory,
                                         MessageConverter rabbitMessageConverter) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(rabbitMessageConverter);
        template.setMandatory(true);
        return template;
    }

    /**
     * Declara colas, DLQ y colas de reintento con TTL.
     * El nombre de la cola de reintento es q.retry.<nombre>.<segundos>.
     */
    @Bean
    public Declarables topologiaAgrocorp() {
        List<org.springframework.amqp.core.Declarable> declarables = new ArrayList<>();
        TopicExchange principal = agrocorpExchange();
        DirectExchange dlx = agrocorpDlx();

        declarables.add(principal);
        declarables.add(dlx);

        for (RabbitPropertiesCustom.Cola cola : properties.getColas()) {
            String nombre = cola.getNombre();
            String dlqNombre = properties.getDlqSuffix() + nombre;

            // Cola principal durable con DLX por defecto.
            Queue queue = QueueBuilder.durable(nombre)
                    .withArgument("x-dead-letter-exchange", properties.getDlx())
                    .withArgument("x-dead-letter-routing-key", dlqNombre)
                    .build();
            declarables.add(queue);
            declarables.add(BindingBuilder.bind(queue).to(principal).with(cola.getRoutingKey()));

            // DLQ durable.
            Queue dlq = QueueBuilder.durable(dlqNombre).build();
            declarables.add(dlq);
            declarables.add(BindingBuilder.bind(dlq).to(dlx).with(dlqNombre));

            // Colas de reintento TTL: al vencer, vuelven a la cola principal.
            for (long ttl : new long[]{5, 30, 300}) {
                String retryNombre = "q.retry." + nombre + "." + ttl;
                Queue retry = QueueBuilder.durable(retryNombre)
                        .withArgument("x-message-ttl", ttl * 1000)
                        .withArgument("x-dead-letter-exchange", "")
                        .withArgument("x-dead-letter-routing-key", nombre)
                        .build();
                declarables.add(retry);
            }
        }

        return new Declarables(declarables);
    }
}
