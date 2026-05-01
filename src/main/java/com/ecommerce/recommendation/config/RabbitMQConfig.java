package com.ecommerce.recommendation.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitMQConfig {

    // Exchange names
    public static final String INTERACTION_EXCHANGE = "interaction.events";
    public static final String RECOMMENDATION_EXCHANGE = "recommendation.events";
    public static final String DEAD_LETTER_EXCHANGE = "dlx.events";

    // Queue names
    public static final String INTERACTION_QUEUE = "interaction.recorded";
    public static final String RECOMMENDATION_REFRESH_QUEUE = "recommendation.refresh";
    public static final String DEAD_LETTER_QUEUE = "dlx.failed";

    // Routing keys
    public static final String INTERACTION_ROUTING_KEY = "interaction.recorded";
    public static final String RECOMMENDATION_ROUTING_KEY = "recommendation.refresh";

    // ----- Exchanges -----

    @Bean
    public TopicExchange interactionExchange() {
        return ExchangeBuilder.topicExchange(INTERACTION_EXCHANGE).durable(true).build();
    }

    @Bean
    public TopicExchange recommendationExchange() {
        return ExchangeBuilder.topicExchange(RECOMMENDATION_EXCHANGE).durable(true).build();
    }

    @Bean
    public DirectExchange deadLetterExchange() {
        return ExchangeBuilder.directExchange(DEAD_LETTER_EXCHANGE).durable(true).build();
    }

    // ----- Queues -----

    @Bean
    public Queue interactionQueue() {
        return QueueBuilder.durable(INTERACTION_QUEUE)
                .withArgument("x-dead-letter-exchange", DEAD_LETTER_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "dlx.interaction")
                .build();
    }

    @Bean
    public Queue recommendationRefreshQueue() {
        return QueueBuilder.durable(RECOMMENDATION_REFRESH_QUEUE)
                .withArgument("x-dead-letter-exchange", DEAD_LETTER_EXCHANGE)
                .withArgument("x-dead-letter-routing-key", "dlx.recommendation")
                .build();
    }

    @Bean
    public Queue deadLetterQueue() {
        return QueueBuilder.durable(DEAD_LETTER_QUEUE).build();
    }

    // ----- Bindings -----

    @Bean
    public Binding interactionBinding() {
        return BindingBuilder.bind(interactionQueue())
                .to(interactionExchange())
                .with(INTERACTION_ROUTING_KEY);
    }

    @Bean
    public Binding recommendationRefreshBinding() {
        return BindingBuilder.bind(recommendationRefreshQueue())
                .to(recommendationExchange())
                .with(RECOMMENDATION_ROUTING_KEY);
    }

    @Bean
    public Binding deadLetterBinding() {
        return BindingBuilder.bind(deadLetterQueue())
                .to(deadLetterExchange())
                .with("dlx.#");
    }

    // ----- Messaging Infrastructure -----

    @Bean
    public MessageConverter jsonMessageConverter() {
        return new Jackson2JsonMessageConverter();
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory connectionFactory) {
        RabbitTemplate template = new RabbitTemplate(connectionFactory);
        template.setMessageConverter(jsonMessageConverter());
        return template;
    }

    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory connectionFactory) {
        SimpleRabbitListenerContainerFactory factory = new SimpleRabbitListenerContainerFactory();
        factory.setConnectionFactory(connectionFactory);
        factory.setMessageConverter(jsonMessageConverter());
        return factory;
    }
}
