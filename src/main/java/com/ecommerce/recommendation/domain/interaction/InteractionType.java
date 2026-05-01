package com.ecommerce.recommendation.domain.interaction;

/**
 * Represents the types of user-product interactions used as signals
 * for both content-based and collaborative filtering algorithms.
 * Higher weight = stronger preference signal.
 */
public enum InteractionType {
    VIEW(1.0),
    WISHLIST(2.0),
    ADD_TO_CART(3.0),
    PURCHASE(5.0),
    RATING(4.0);

    private final double weight;

    InteractionType(double weight) {
        this.weight = weight;
    }

    public double getWeight() {
        return weight;
    }
}
