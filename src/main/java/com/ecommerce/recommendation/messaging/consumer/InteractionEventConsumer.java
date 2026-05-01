package com.ecommerce.recommendation.messaging.consumer;

import com.ecommerce.recommendation.config.RabbitMQConfig;
import com.ecommerce.recommendation.messaging.event.InteractionRecordedEvent;
import com.rabbitmq.client.Channel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

import java.io.IOException;

/**
 * Consumes InteractionRecordedEvent messages from RabbitMQ.
 *
 * Responsibilities:
 * - Audit logging of user interaction events for analytics pipelines
 * - Could be extended to update real-time dashboards or trigger ML model retraining
 *
 * Uses manual acknowledgement to prevent message loss on consumer failure.
 */
@Component
@Slf4j
public class InteractionEventConsumer {

    @RabbitListener(
        queues = RabbitMQConfig.INTERACTION_QUEUE,
        containerFactory = "rabbitListenerContainerFactory"
    )
    public void onInteractionRecorded(
            InteractionRecordedEvent event,
            Channel channel,
            @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) throws IOException {

        try {
            log.info("Consumed InteractionRecordedEvent: userId={} productId={} type={} occurredAt={}",
                    event.getUserId(), event.getProductId(),
                    event.getInteractionType(), event.getOccurredAt());

            // Extensibility hook: feed into analytics pipeline, update click-stream store, etc.
            processInteractionAudit(event);

            channel.basicAck(deliveryTag, false);
        } catch (Exception ex) {
            log.error("Failed to process InteractionRecordedEvent for userId={}: {}",
                    event.getUserId(), ex.getMessage());
            // Nack and requeue=false → message goes to dead-letter queue
            channel.basicNack(deliveryTag, false, false);
        }
    }

    private void processInteractionAudit(InteractionRecordedEvent event) {
        // Placeholder for analytics integration (e.g., Kafka, ClickHouse, BigQuery)
        log.debug("Audit: user {} performed {} on product {} at {}",
                event.getUserId(), event.getInteractionType(),
                event.getProductId(), event.getOccurredAt());
    }
}
