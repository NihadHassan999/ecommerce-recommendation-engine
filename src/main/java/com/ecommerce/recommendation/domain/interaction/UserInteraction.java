package com.ecommerce.recommendation.domain.interaction;

import com.ecommerce.recommendation.domain.product.Product;
import com.ecommerce.recommendation.domain.user.User;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.*;

import java.time.LocalDateTime;

@Entity
@Table(
    name = "user_interactions",
    indexes = {
        @Index(name = "idx_interaction_user", columnList = "user_id"),
        @Index(name = "idx_interaction_product", columnList = "product_id"),
        @Index(name = "idx_interaction_user_product", columnList = "user_id, product_id")
    }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class UserInteraction {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private InteractionType type;

    /**
     * Explicit rating (1.0–5.0). Only populated when type = RATING.
     */
    @DecimalMin("1.0")
    @DecimalMax("5.0")
    private Double rating;

    @Column(name = "interacted_at", nullable = false)
    private LocalDateTime interactedAt;

    @PrePersist
    protected void onCreate() {
        if (interactedAt == null) {
            interactedAt = LocalDateTime.now();
        }
    }

    /**
     * Returns the effective score of this interaction for algorithm use.
     * For RATING type, maps the 1–5 star rating to a weighted score.
     * For all others, returns the interaction type's base weight.
     */
    public double effectiveScore() {
        if (type == InteractionType.RATING && rating != null) {
            return (rating / 5.0) * type.getWeight();
        }
        return type.getWeight();
    }
}
