package com.ecommerce.recommendation.messaging.publisher;

import com.ecommerce.recommendation.config.RabbitMQConfig;
import com.ecommerce.recommendation.messaging.event.InteractionRecordedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class InteractionEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publish(InteractionRecordedEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.INTERACTION_EXCHANGE,
                    RabbitMQConfig.INTERACTION_ROUTING_KEY,
                    event
            );
            log.debug("Published InteractionRecordedEvent userId={} productId={} type={}",
                    event.getUserId(), event.getProductId(), event.getInteractionType());
        } catch (Exception ex) {
            log.error("Failed to publish InteractionRecordedEvent for userId={}: {}",
                    event.getUserId(), ex.getMessage());
        }
    }
}
