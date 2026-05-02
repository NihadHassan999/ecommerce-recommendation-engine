package com.ecommerce.recommendation.recommendation.algorithm;

import com.ecommerce.recommendation.domain.product.Product;
import lombok.AllArgsConstructor;
import lombok.Getter;

/**
 * Carries a product together with its computed recommendation score.
 */
@Getter
@AllArgsConstructor
public class ScoredProduct implements Comparable<ScoredProduct> {

    private final Product product;
    private final double score;

    @Override
    public int compareTo(ScoredProduct other) {
        // Descending by score
        return Double.compare(other.score, this.score);
    }
}
