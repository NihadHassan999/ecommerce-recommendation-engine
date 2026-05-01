package com.ecommerce.recommendation.messaging.event;

import com.ecommerce.recommendation.domain.interaction.InteractionType;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Event published to RabbitMQ whenever a user interacts with a product.
 * Consumers use this to trigger asynchronous recommendation refresh.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InteractionRecordedEvent {

    private Long userId;
    private Long productId;
    private InteractionType interactionType;
    private Double rating;
    private LocalDateTime occurredAt;
}
