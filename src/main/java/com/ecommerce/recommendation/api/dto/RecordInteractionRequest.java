package com.ecommerce.recommendation.api.dto;

import com.ecommerce.recommendation.domain.interaction.InteractionType;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class RecordInteractionRequest {

    @NotNull(message = "Product ID is required")
    private Long productId;

    @NotNull(message = "Interaction type is required")
    private InteractionType type;

    @DecimalMin(value = "1.0", message = "Rating must be at least 1.0")
    @DecimalMax(value = "5.0", message = "Rating cannot exceed 5.0")
    private Double rating;
}
