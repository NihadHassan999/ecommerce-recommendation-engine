package com.ecommerce.recommendation.api.response;

import com.ecommerce.recommendation.recommendation.engine.RecommendationResult;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class RecommendationResponse {

    private final Long userId;
    private final List<ProductSummary> recommendations;
    private final String strategyUsed;
    private final LocalDateTime generatedAt;
    private final int totalCandidatesEvaluated;

    @Getter
    @Builder
    public static class ProductSummary {
        private final Long id;
        private final String name;
        private final String category;
        private final double price;
        private final double score;
        private final double averageRating;
    }

    public static RecommendationResponse from(RecommendationResult result) {
        List<ProductSummary> summaries = result.getRecommendations().stream()
                .map(sp -> ProductSummary.builder()
                        .id(sp.getProduct().getId())
                        .name(sp.getProduct().getName())
                        .category(sp.getProduct().getCategory().name())
                        .price(sp.getProduct().getPrice().doubleValue())
                        .score(sp.getScore())
                        .averageRating(sp.getProduct().getAverageRating())
                        .build())
                .toList();

        return RecommendationResponse.builder()
                .userId(result.getUserId())
                .recommendations(summaries)
                .strategyUsed(result.getStrategyUsed().name())
                .generatedAt(result.getGeneratedAt())
                .totalCandidatesEvaluated(result.getTotalCandidatesEvaluated())
                .build();
    }
}
