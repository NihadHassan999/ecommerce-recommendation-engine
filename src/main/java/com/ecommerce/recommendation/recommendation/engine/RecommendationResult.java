package com.ecommerce.recommendation.recommendation.engine;

import com.ecommerce.recommendation.recommendation.algorithm.ScoredProduct;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class RecommendationResult {

    private final Long userId;
    private final List<ScoredProduct> recommendations;
    private final RecommendationStrategy strategyUsed;
    private final LocalDateTime generatedAt;
    private final int totalCandidatesEvaluated;

    public enum RecommendationStrategy {
        CONTENT_BASED,
        COLLABORATIVE,
        HYBRID,
        FALLBACK_TOP_RATED
    }
}
