package com.ecommerce.recommendation.messaging.publisher;

import com.ecommerce.recommendation.config.RabbitMQConfig;
import com.ecommerce.recommendation.messaging.event.RecommendationRefreshEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class RecommendationEventPublisher {

    private final RabbitTemplate rabbitTemplate;

    public void publishRefresh(RecommendationRefreshEvent event) {
        try {
            rabbitTemplate.convertAndSend(
                    RabbitMQConfig.RECOMMENDATION_EXCHANGE,
                    RabbitMQConfig.RECOMMENDATION_ROUTING_KEY,
                    event
            );
            log.debug("Published RecommendationRefreshEvent userId={} reason={}",
                    event.getUserId(), event.getReason());
        } catch (Exception ex) {
            log.error("Failed to publish RecommendationRefreshEvent for userId={}: {}",
                    event.getUserId(), ex.getMessage());
        }
    }
}
