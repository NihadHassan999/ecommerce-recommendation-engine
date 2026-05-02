package com.ecommerce.recommendation.recommendation.engine;

import com.ecommerce.recommendation.domain.interaction.InteractionService;
import com.ecommerce.recommendation.domain.interaction.UserInteraction;
import com.ecommerce.recommendation.domain.product.Product;
import com.ecommerce.recommendation.domain.product.ProductService;
import com.ecommerce.recommendation.recommendation.algorithm.CollaborativeFilter;
import com.ecommerce.recommendation.recommendation.algorithm.ContentBasedFilter;
import com.ecommerce.recommendation.recommendation.algorithm.ScoredProduct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Hybrid Recommendation Engine.
 *
 * Combines content-based and collaborative filtering scores using a
 * configurable weighted blend:
 *
 *   hybridScore(p) = contentWeight * cbScore(p) + collaborativeWeight * cfScore(p)
 *
 * Falls back to top-rated products when a user has no interaction history.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class RecommendationEngine {

    private final ContentBasedFilter contentBasedFilter;
    private final CollaborativeFilter collaborativeFilter;
    private final InteractionService interactionService;
    private final ProductService productService;

    @Value("${recommendation.engine.default-limit:10}")
    private int defaultLimit;

    @Value("${recommendation.engine.content-weight:0.5}")
    private double contentWeight;

    @Value("${recommendation.engine.collaborative-weight:0.5}")
    private double collaborativeWeight;

    private static final double MIN_TOP_RATED_SCORE = 3.5;

    /**
     * Generates hybrid recommendations for the given user.
     *
     * @param userId the target user
     * @param limit  max number of recommendations to return (0 → defaultLimit)
     */
    public RecommendationResult recommend(Long userId, int limit) {
        int effectiveLimit = limit > 0 ? limit : defaultLimit;

        List<UserInteraction> interactions = interactionService.findByUser(userId);
        Set<Long> alreadySeen = interactions.stream()
                .map(i -> i.getProduct().getId())
                .collect(Collectors.toSet());

        if (interactions.isEmpty()) {
            return buildFallbackResult(userId, effectiveLimit, alreadySeen);
        }

        List<ScoredProduct> cbResults = contentBasedFilter.recommend(interactions, alreadySeen);
        List<ScoredProduct> cfResults = collaborativeFilter.recommend(userId, alreadySeen);

        // Determine strategy label
        boolean hasCB = !cbResults.isEmpty();
        boolean hasCF = !cfResults.isEmpty();

        if (!hasCB && !hasCF) {
            return buildFallbackResult(userId, effectiveLimit, alreadySeen);
        }

        RecommendationResult.RecommendationStrategy strategy = resolveStrategy(hasCB, hasCF);

        // Normalize each list to [0, 1] then blend
        Map<Long, Double> cbScores = normalizeScores(cbResults);
        Map<Long, Double> cfScores = normalizeScores(cfResults);

        Set<Long> allCandidateIds = new HashSet<>();
        allCandidateIds.addAll(cbScores.keySet());
        allCandidateIds.addAll(cfScores.keySet());

        // Build product lookup from both result sets
        Map<Long, Product> productLookup = buildProductLookup(cbResults, cfResults);

        List<ScoredProduct> hybridResults = allCandidateIds.stream()
                .filter(productLookup::containsKey)
                .map(pid -> {
                    double hybridScore =
                            contentWeight * cbScores.getOrDefault(pid, 0.0) +
                            collaborativeWeight * cfScores.getOrDefault(pid, 0.0);
                    return new ScoredProduct(productLookup.get(pid), hybridScore);
                })
                .sorted()
                .limit(effectiveLimit)
                .collect(Collectors.toList());

        log.info("Recommendation for userId={}: strategy={} count={} (CB={}, CF={})",
                userId, strategy, hybridResults.size(), cbResults.size(), cfResults.size());

        return RecommendationResult.builder()
                .userId(userId)
                .recommendations(hybridResults)
                .strategyUsed(strategy)
                .generatedAt(LocalDateTime.now())
                .totalCandidatesEvaluated(allCandidateIds.size())
                .build();
    }

    private RecommendationResult buildFallbackResult(Long userId, int limit, Set<Long> alreadySeen) {
        log.info("Falling back to top-rated products for userId={}", userId);
        List<ScoredProduct> topRated = productService.findAll().stream()
                .filter(p -> !alreadySeen.contains(p.getId()))
                .filter(p -> p.getAverageRating() >= MIN_TOP_RATED_SCORE)
                .sorted(Comparator.comparingDouble(Product::getAverageRating).reversed())
                .limit(limit)
                .map(p -> new ScoredProduct(p, p.getAverageRating()))
                .toList();

        return RecommendationResult.builder()
                .userId(userId)
                .recommendations(topRated)
                .strategyUsed(RecommendationResult.RecommendationStrategy.FALLBACK_TOP_RATED)
                .generatedAt(LocalDateTime.now())
                .totalCandidatesEvaluated(topRated.size())
                .build();
    }

    private RecommendationResult.RecommendationStrategy resolveStrategy(boolean hasCB, boolean hasCF) {
        if (hasCB && hasCF) return RecommendationResult.RecommendationStrategy.HYBRID;
        if (hasCB) return RecommendationResult.RecommendationStrategy.CONTENT_BASED;
        return RecommendationResult.RecommendationStrategy.COLLABORATIVE;
    }

    /**
     * Normalizes a list of ScoredProducts to [0, 1] range using min-max scaling.
     */
    private Map<Long, Double> normalizeScores(List<ScoredProduct> products) {
        if (products.isEmpty()) return Collections.emptyMap();

        double max = products.stream().mapToDouble(ScoredProduct::getScore).max().orElse(1.0);
        double min = products.stream().mapToDouble(ScoredProduct::getScore).min().orElse(0.0);
        double range = max - min;

        return products.stream().collect(Collectors.toMap(
                sp -> sp.getProduct().getId(),
                sp -> range == 0 ? 1.0 : (sp.getScore() - min) / range
        ));
    }

    private Map<Long, Product> buildProductLookup(List<ScoredProduct> cb, List<ScoredProduct> cf) {
        Map<Long, Product> map = new HashMap<>();
        cb.forEach(sp -> map.put(sp.getProduct().getId(), sp.getProduct()));
        cf.forEach(sp -> map.put(sp.getProduct().getId(), sp.getProduct()));
        return map;
    }
}
