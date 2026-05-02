package com.ecommerce.recommendation.recommendation.algorithm;

import com.ecommerce.recommendation.domain.interaction.InteractionService;
import com.ecommerce.recommendation.domain.interaction.UserInteraction;
import com.ecommerce.recommendation.domain.product.Product;
import com.ecommerce.recommendation.domain.product.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * User-Based Collaborative Filtering algorithm.
 *
 * Finds the k nearest neighbors of the target user using Pearson correlation
 * on their shared product interaction scores, then aggregates their interactions
 * to surface products the target user hasn't seen yet.
 *
 * Steps:
 * 1. Build the target user's score vector  (productId → effectiveScore)
 * 2. Find candidate neighbor users who share at least N common products
 * 3. Compute Pearson similarity for each neighbor
 * 4. Take top-K neighbors, aggregate their unseen products weighted by similarity
 * 5. Return ranked product list
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class CollaborativeFilter {

    private final InteractionService interactionService;
    private final ProductService productService;

    @Value("${recommendation.collaborative.min-common-interactions:2}")
    private int minCommonInteractions;

    @Value("${recommendation.collaborative.max-neighbors:50}")
    private int maxNeighbors;

    @Value("${recommendation.collaborative.max-results:20}")
    private int maxResults;

    public List<ScoredProduct> recommend(Long userId, Set<Long> alreadySeen) {
        // Step 1: target user's interaction vector
        List<UserInteraction> userInteractions = interactionService.findByUser(userId);
        if (userInteractions.isEmpty()) {
            return Collections.emptyList();
        }

        Map<Long, Double> targetVector = toScoreVector(userInteractions);
        List<Long> targetProductIds = new ArrayList<>(targetVector.keySet());

        // Step 2: find neighbors (users who touched the same products)
        List<Long> candidateNeighborIds = interactionService
                .findNeighborUserIds(targetProductIds, userId);

        if (candidateNeighborIds.isEmpty()) {
            return Collections.emptyList();
        }

        // Limit neighbor candidates before fetching all their interactions
        List<Long> neighborSample = candidateNeighborIds.stream()
                .limit((long) maxNeighbors * 2)
                .toList();

        // Step 3: fetch all neighbor interactions and group by user
        List<UserInteraction> neighborInteractions = interactionService.findByUserIds(neighborSample);
        Map<Long, Map<Long, Double>> neighborVectors = groupByUser(neighborInteractions);

        // Step 4: Pearson correlation for each neighbor
        Map<Long, Double> similarities = new HashMap<>();
        for (Map.Entry<Long, Map<Long, Double>> entry : neighborVectors.entrySet()) {
            Long neighborId = entry.getKey();
            Map<Long, Double> neighborVector = entry.getValue();
            long commonCount = targetVector.keySet().stream()
                    .filter(neighborVector::containsKey).count();
            if (commonCount < minCommonInteractions) {
                continue;
            }
            double similarity = pearsonCorrelation(targetVector, neighborVector);
            if (similarity > 0) {
                similarities.put(neighborId, similarity);
            }
        }

        if (similarities.isEmpty()) {
            return Collections.emptyList();
        }

        // Take top-K neighbors
        List<Long> topNeighbors = similarities.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(maxNeighbors)
                .map(Map.Entry::getKey)
                .toList();

        // Step 5: aggregate unseen products weighted by neighbor similarity
        Map<Long, Double> aggregatedScores = new HashMap<>();
        for (Long neighborId : topNeighbors) {
            double simScore = similarities.get(neighborId);
            Map<Long, Double> neighborVector = neighborVectors.get(neighborId);
            for (Map.Entry<Long, Double> interaction : neighborVector.entrySet()) {
                Long productId = interaction.getKey();
                if (!alreadySeen.contains(productId)) {
                    aggregatedScores.merge(productId, simScore * interaction.getValue(), Double::sum);
                }
            }
        }

        if (aggregatedScores.isEmpty()) {
            return Collections.emptyList();
        }

        // Fetch and rank products
        List<Long> topProductIds = aggregatedScores.entrySet().stream()
                .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
                .limit(maxResults)
                .map(Map.Entry::getKey)
                .toList();

        Map<Long, Product> productMap = productService.findByIds(topProductIds)
                .stream()
                .collect(Collectors.toMap(Product::getId, p -> p));

        return topProductIds.stream()
                .filter(productMap::containsKey)
                .map(id -> new ScoredProduct(productMap.get(id), aggregatedScores.get(id)))
                .sorted()
                .collect(Collectors.toList());
    }

    private Map<Long, Double> toScoreVector(List<UserInteraction> interactions) {
        Map<Long, Double> vector = new HashMap<>();
        for (UserInteraction i : interactions) {
            vector.merge(i.getProduct().getId(), i.effectiveScore(), Double::sum);
        }
        return vector;
    }

    private Map<Long, Map<Long, Double>> groupByUser(List<UserInteraction> interactions) {
        Map<Long, Map<Long, Double>> grouped = new HashMap<>();
        for (UserInteraction i : interactions) {
            Long uid = i.getUser().getId();
            Long pid = i.getProduct().getId();
            grouped.computeIfAbsent(uid, k -> new HashMap<>())
                    .merge(pid, i.effectiveScore(), Double::sum);
        }
        return grouped;
    }

    /**
     * Pearson correlation coefficient between two sparse interaction vectors.
     * Only considers the intersection of items both users have rated.
     */
    private double pearsonCorrelation(Map<Long, Double> v1, Map<Long, Double> v2) {
        Set<Long> common = new HashSet<>(v1.keySet());
        common.retainAll(v2.keySet());

        int n = common.size();
        if (n == 0) return 0.0;

        double sum1 = 0, sum2 = 0, sum1Sq = 0, sum2Sq = 0, pSum = 0;

        for (Long key : common) {
            double a = v1.get(key);
            double b = v2.get(key);
            sum1 += a;
            sum2 += b;
            sum1Sq += a * a;
            sum2Sq += b * b;
            pSum += a * b;
        }

        double num = pSum - (sum1 * sum2 / n);
        double den = Math.sqrt((sum1Sq - sum1 * sum1 / n) * (sum2Sq - sum2 * sum2 / n));

        return den == 0 ? 0.0 : num / den;
    }
}
