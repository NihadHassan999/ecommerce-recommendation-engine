package com.ecommerce.recommendation.recommendation.algorithm;

import com.ecommerce.recommendation.domain.interaction.InteractionService;
import com.ecommerce.recommendation.domain.interaction.InteractionType;
import com.ecommerce.recommendation.domain.interaction.UserInteraction;
import com.ecommerce.recommendation.domain.product.Category;
import com.ecommerce.recommendation.domain.product.Product;
import com.ecommerce.recommendation.domain.product.ProductService;
import com.ecommerce.recommendation.domain.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CollaborativeFilterTest {

    @Mock
    private InteractionService interactionService;

    @Mock
    private ProductService productService;

    @InjectMocks
    private CollaborativeFilter collaborativeFilter;

    private User targetUser;
    private User neighborUser;
    private Product productA;
    private Product productB;
    private Product productC;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(collaborativeFilter, "minCommonInteractions", 1);
        ReflectionTestUtils.setField(collaborativeFilter, "maxNeighbors", 10);
        ReflectionTestUtils.setField(collaborativeFilter, "maxResults", 20);

        targetUser = User.builder().id(1L).name("Alice").email("alice@example.com").build();
        neighborUser = User.builder().id(2L).name("Bob").email("bob@example.com").build();

        productA = Product.builder().id(10L).name("Product A").category(Category.ELECTRONICS)
                .price(BigDecimal.valueOf(50)).averageRating(4.0).ratingCount(5L).build();
        productB = Product.builder().id(11L).name("Product B").category(Category.ELECTRONICS)
                .price(BigDecimal.valueOf(60)).averageRating(4.5).ratingCount(3L).build();
        productC = Product.builder().id(12L).name("Product C").category(Category.ELECTRONICS)
                .price(BigDecimal.valueOf(70)).averageRating(4.2).ratingCount(4L).build();
    }

    @Test
    void shouldReturnEmptyWhenUserHasNoInteractions() {
        when(interactionService.findByUser(1L)).thenReturn(List.of());
        List<ScoredProduct> result = collaborativeFilter.recommend(1L, Set.of());
        assertThat(result).isEmpty();
    }

    @Test
    void shouldReturnEmptyWhenNoNeighborsFound() {
        UserInteraction i = UserInteraction.builder()
                .user(targetUser).product(productA).type(InteractionType.PURCHASE).build();

        when(interactionService.findByUser(1L)).thenReturn(List.of(i));
        when(interactionService.findNeighborUserIds(anyList(), eq(1L))).thenReturn(List.of());

        List<ScoredProduct> result = collaborativeFilter.recommend(1L, Set.of());
        assertThat(result).isEmpty();
    }

    @Test
    void shouldRecommendProductsInteractedByNeighbors() {
        // Target user interacted with productA
        UserInteraction targetInteraction = UserInteraction.builder()
                .user(targetUser).product(productA).type(InteractionType.PURCHASE).build();

        // Neighbor interacted with productA (common) and productC (unseen by target)
        UserInteraction neighborInteractionA = UserInteraction.builder()
                .user(neighborUser).product(productA).type(InteractionType.PURCHASE).build();
        UserInteraction neighborInteractionC = UserInteraction.builder()
                .user(neighborUser).product(productC).type(InteractionType.VIEW).build();

        when(interactionService.findByUser(1L)).thenReturn(List.of(targetInteraction));
        when(interactionService.findNeighborUserIds(anyList(), eq(1L))).thenReturn(List.of(2L));
        when(interactionService.findByUserIds(anyList()))
                .thenReturn(List.of(neighborInteractionA, neighborInteractionC));
        when(productService.findByIds(anyList())).thenReturn(List.of(productC));

        List<ScoredProduct> results = collaborativeFilter.recommend(1L, Set.of(10L));

        assertThat(results).isNotEmpty();
        assertThat(results.get(0).getProduct().getId()).isEqualTo(productC.getId());
    }
}
