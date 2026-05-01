package com.ecommerce.recommendation.domain.interaction;

import com.ecommerce.recommendation.domain.product.ProductService;
import com.ecommerce.recommendation.domain.user.UserService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class InteractionService {

    private final InteractionRepository interactionRepository;
    private final UserService userService;
    private final ProductService productService;

    @Transactional
    public UserInteraction record(Long userId, Long productId, InteractionType type, Double rating) {
        var user = userService.findById(userId);
        var product = productService.findById(productId);

        if (type == InteractionType.RATING && rating != null) {
            productService.updateRating(productId, rating);
        }

        UserInteraction interaction = UserInteraction.builder()
                .user(user)
                .product(product)
                .type(type)
                .rating(rating)
                .build();

        UserInteraction saved = interactionRepository.save(interaction);
        log.info("Recorded interaction userId={} productId={} type={}", userId, productId, type);
        return saved;
    }

    @Transactional(readOnly = true)
    public List<UserInteraction> findByUser(Long userId) {
        return interactionRepository.findByUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<Long> findProductIdsByUser(Long userId) {
        return interactionRepository.findProductIdsByUserId(userId);
    }

    @Transactional(readOnly = true)
    public List<Long> findNeighborUserIds(List<Long> productIds, Long excludeUserId) {
        return interactionRepository.findUserIdsWhoInteractedWith(productIds, excludeUserId);
    }

    @Transactional(readOnly = true)
    public List<UserInteraction> findByUserIds(List<Long> userIds) {
        return interactionRepository.findByUserIdIn(userIds);
    }
}
