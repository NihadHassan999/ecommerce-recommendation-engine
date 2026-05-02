package com.ecommerce.recommendation.api.controller;

import com.ecommerce.recommendation.api.dto.RecordInteractionRequest;
import com.ecommerce.recommendation.api.response.ApiResponse;
import com.ecommerce.recommendation.api.response.RecommendationResponse;
import com.ecommerce.recommendation.recommendation.service.RecommendationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/recommendations")
@RequiredArgsConstructor
public class RecommendationController {

    private final RecommendationService recommendationService;

    /**
     * GET /api/v1/recommendations/users/{userId}
     * Returns personalized product recommendations for the given user.
     *
     * @param userId the target user
     * @param limit  max items to return (default 10, max 50)
     */
    @GetMapping("/users/{userId}")
    public ResponseEntity<ApiResponse<RecommendationResponse>> getRecommendations(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "10") int limit) {

        int effectiveLimit = Math.min(Math.max(1, limit), 50);
        RecommendationResponse response = recommendationService.getRecommendations(userId, effectiveLimit);
        return ResponseEntity.ok(ApiResponse.ok(response));
    }

    /**
     * POST /api/v1/recommendations/users/{userId}/interactions
     * Records a user-product interaction and asynchronously triggers
     * a recommendation refresh via RabbitMQ.
     */
    @PostMapping("/users/{userId}/interactions")
    public ResponseEntity<ApiResponse<String>> recordInteraction(
            @PathVariable Long userId,
            @Valid @RequestBody RecordInteractionRequest request) {

        recommendationService.recordInteraction(userId, request.getProductId(),
                request.getType(), request.getRating());

        return ResponseEntity.status(HttpStatus.ACCEPTED)
                .body(ApiResponse.ok("Interaction recorded and recommendation refresh triggered"));
    }
}
