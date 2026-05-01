package com.ecommerce.recommendation.messaging.consumer;

import com.ecommerce.recommendation.config.RabbitMQConfig;
import com.ecommerce.recommendation.messaging.event.RecommendationRefreshEvent;
import com.ecommerce.recommendation.recommendation.engine.RecommendationEngine;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Consumes RecommendationRefreshEvent messages from RabbitMQ.
 *
 * Asynchronously re-runs the recommendation engine for the affected user
 * so that subsequent API calls return fresh results without blocking the
 * interaction-recording request path.
 *
 * In a production system this would write results to a cache (Redis, etc.).
 * Here it logs the refresh to demonstrate the async pipeline.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RecommendationRefreshConsumer {

    private final RecommendationEngine recommendationEngine;

    @RabbitListener(
        queues = RabbitMQConfig.RECOMMENDATION_REFRESH_QUEUE,
        containerFactory = "rabbitListenerContainerFactory"
    )
    public void onRecommendationRefresh(
            RecommendationRefreshEvent event,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {

        try {
            log.info("Consuming RecommendationRefreshEvent: userId={} reason={} requestedAt={}",
                    event.getUserId(), event.getReason(), event.getRequestedAt());

            var result = recommendationEngine.recommend(event.getUserId(), 10);

            log.info("Recommendation refresh complete for userId={}: strategy={} count={}",
                    event.getUserId(), result.getStrategyUsed(), result.getRecommendations().size());

            // Production extension: cache result in Redis keyed by userId
            // redisCache.put("rec:" + event.getUserId(), result);

            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("Failed to refresh recommendations for userId={}: {}",
                    event.getUserId(), ex.getMessage());
            channel.basicNack(deliveryTag, false, false);
        }
    }
}
