package com.ecommerce.recommendation.domain.interaction;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class InteractionTypeTest {

    @Test
    void purchaseShouldHaveHighestWeight() {
        double purchaseWeight = InteractionType.PURCHASE.getWeight();
        for (InteractionType type : InteractionType.values()) {
            if (type != InteractionType.PURCHASE) {
                assertThat(purchaseWeight).isGreaterThanOrEqualTo(type.getWeight());
            }
        }
    }

    @ParameterizedTest
    @EnumSource(InteractionType.class)
    void allTypesShouldHavePositiveWeight(InteractionType type) {
        assertThat(type.getWeight()).isGreaterThan(0.0);
    }

    @Test
    void effectiveScoreForRatingShouldScaleWithStars() {
        UserInteraction fiveStar = UserInteraction.builder()
                .type(InteractionType.RATING).rating(5.0).build();
        UserInteraction oneStar = UserInteraction.builder()
                .type(InteractionType.RATING).rating(1.0).build();

        assertThat(fiveStar.effectiveScore()).isGreaterThan(oneStar.effectiveScore());
    }

    @Test
    void effectiveScoreForNonRatingTypeShouldEqualTypeWeight() {
        UserInteraction purchase = UserInteraction.builder()
                .type(InteractionType.PURCHASE).build();
        assertThat(purchase.effectiveScore()).isEqualTo(InteractionType.PURCHASE.getWeight());
    }
}
