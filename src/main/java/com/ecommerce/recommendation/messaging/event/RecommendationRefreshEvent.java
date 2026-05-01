package com.ecommerce.recommendation.messaging.event;

import lombok.*;

import java.time.LocalDateTime;

/**
 * Event published to trigger a recommendation cache refresh for a specific user.
 * Decouples the interaction recording path from the recommendation computation.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class RecommendationRefreshEvent {

    private Long userId;
    private String reason;
    private LocalDateTime requestedAt;
}
