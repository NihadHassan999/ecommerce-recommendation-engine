package com.ecommerce.recommendation.recommendation.service;

import com.ecommerce.recommendation.api.response.RecommendationResponse;
import com.ecommerce.recommendation.domain.interaction.InteractionService;
import com.ecommerce.recommendation.domain.interaction.InteractionType;
import com.ecommerce.recommendation.domain.interaction.UserInteraction;
import com.ecommerce.recommendation.messaging.event.InteractionRecordedEvent;
import com.ecommerce.recommendation.messaging.event.RecommendationRefreshEvent;
import com.ecommerce.recommendation.messaging.publisher.InteractionEventPublisher;
import com.ecommerce.recommendation.messaging.publisher.RecommendationEventPublisher;
import com.ecommerce.recommendation.recommendation.engine.RecommendationEngine;
import com.ecommerce.recommendation.recommendation.engine.RecommendationResult;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
@Slf4j
public class RecommendationService {

    private final RecommendationEngine recommendationEngine;
    private final InteractionService interactionService;
    private final InteractionEventPublisher interactionEventPublisher;
    private final RecommendationEventPublisher recommendationEventPublisher;

    /**
     * Returns personalized recommendations for the user by invoking the hybrid engine.
     */
    @Transactional(readOnly = true)
    public RecommendationResponse getRecommendations(Long userId, int limit) {
        RecommendationResult result = recommendationEngine.recommend(userId, limit);
        return RecommendationResponse.from(result);
    }

    /**
     * Records a user interaction in the database, then publishes two events:
     * 1. InteractionRecordedEvent  – for downstream analytics / audit consumers
     * 2. RecommendationRefreshEvent – triggers async re-computation of the user's recommendations
     *
     * Publishing is fire-and-forget; failures are logged but do not roll back the transaction.
     */
    @Transactional
    public UserInteraction recordInteraction(Long userId, Long productId,
                                              InteractionType type, Double rating) {
        UserInteraction saved = interactionService.record(userId, productId, type, rating);

        // Async event: interaction audit trail
        interactionEventPublisher.publish(InteractionRecordedEvent.builder()
                .userId(userId)
                .productId(productId)
                .interactionType(type)
                .rating(rating)
                .occurredAt(LocalDateTime.now())
                .build());

        // Async event: trigger recommendation refresh for this user
        recommendationEventPublisher.publishRefresh(RecommendationRefreshEvent.builder()
                .userId(userId)
                .reason("interaction:" + type.name().toLowerCase())
                .requestedAt(LocalDateTime.now())
                .build());

        log.info("Interaction recorded and events published for userId={} productId={}", userId, productId);
        return saved;
    }
}
