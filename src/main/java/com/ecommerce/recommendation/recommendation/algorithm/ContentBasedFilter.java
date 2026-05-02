package com.ecommerce.recommendation.recommendation.algorithm;

import com.ecommerce.recommendation.domain.interaction.UserInteraction;
import com.ecommerce.recommendation.domain.product.Category;
import com.ecommerce.recommendation.domain.product.Product;
import com.ecommerce.recommendation.domain.product.ProductService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Content-Based Filtering algorithm.
 *
 * Builds a weighted user profile from their interaction history, then scores
 * each candidate product by cosine similarity against that profile.
 *
 * Profile vector dimensions:
 *  - One dimension per known product tag (TF-style term frequency from interactions)
 *  - One dimension per Category (interaction-weighted)
 *
 * Similarity = cosine(userProfile, productVector)
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class ContentBasedFilter {

    private final ProductService productService;

    @Value("${recommendation.content-based.min-similarity-score:0.2}")
    private double minSimilarityScore;

    @Value("${recommendation.content-based.max-results:20}")
    private int maxResults;

    /**
     * Produces recommendations for a user based on their interaction history.
     *
     * @param interactions  the user's full interaction history
     * @param alreadySeen   product IDs the user has already interacted with
     * @return list of scored products, descending by score
     */
    public List<ScoredProduct> recommend(List<UserInteraction> interactions, Set<Long> alreadySeen) {
        if (interactions.isEmpty()) {
            log.debug("ContentBasedFilter: no interactions, returning empty list");
            return Collections.emptyList();
        }

        Map<String, Double> userProfile = buildUserProfile(interactions);
        if (userProfile.isEmpty()) {
            return Collections.emptyList();
        }

        double profileNorm = vectorNorm(userProfile.values());

        List<Product> candidates = productService.findAll().stream()
                .filter(p -> !alreadySeen.contains(p.getId()))
                .toList();

        return candidates.stream()
                .map(product -> {
                    Map<String, Double> productVector = buildProductVector(product);
                    double score = cosineSimilarity(userProfile, productNorm(productVector), profileNorm, productVector);
                    return new ScoredProduct(product, score);
                })
                .filter(sp -> sp.getScore() >= minSimilarityScore)
                .sorted()
                .limit(maxResults)
                .collect(Collectors.toList());
    }

    /**
     * Builds a weighted feature vector representing the user's preference profile.
     * Tags and categories from interacted products are weighted by interaction score.
     */
    private Map<String, Double> buildUserProfile(List<UserInteraction> interactions) {
        Map<String, Double> profile = new HashMap<>();

        for (UserInteraction interaction : interactions) {
            Product product = interaction.getProduct();
            double weight = interaction.effectiveScore();

            // Tag features
            for (String tag : product.getTagList()) {
                String key = "tag:" + tag.trim().toLowerCase();
                profile.merge(key, weight, Double::sum);
            }

            // Category feature
            String categoryKey = "category:" + product.getCategory().name();
            profile.merge(categoryKey, weight, Double::sum);
        }

        return profile;
    }

    /**
     * Builds a unit feature vector for a product (tags + category).
     */
    private Map<String, Double> buildProductVector(Product product) {
        Map<String, Double> vector = new HashMap<>();

        for (String tag : product.getTagList()) {
            String key = "tag:" + tag.trim().toLowerCase();
            vector.put(key, 1.0);
        }

        vector.put("category:" + product.getCategory().name(), 1.0);
        return vector;
    }

    private double cosineSimilarity(Map<String, Double> profile, double productNorm,
                                     double profileNorm, Map<String, Double> productVector) {
        if (profileNorm == 0 || productNorm == 0) {
            return 0.0;
        }

        double dotProduct = 0.0;
        for (Map.Entry<String, Double> entry : productVector.entrySet()) {
            Double profileValue = profile.get(entry.getKey());
            if (profileValue != null) {
                dotProduct += profileValue * entry.getValue();
            }
        }

        return dotProduct / (profileNorm * productNorm);
    }

    private double vectorNorm(Collection<Double> values) {
        return Math.sqrt(values.stream().mapToDouble(v -> v * v).sum());
    }

    private double productNorm(Map<String, Double> productVector) {
        return vectorNorm(productVector.values());
    }
}
