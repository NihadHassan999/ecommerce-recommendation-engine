package com.ecommerce.recommendation.recommendation.algorithm;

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
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContentBasedFilterTest {

    @Mock
    private ProductService productService;

    @InjectMocks
    private ContentBasedFilter contentBasedFilter;

    private User user;
    private Product electronicsProduct;
    private Product clothingProduct;
    private Product anotherElectronicsProduct;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(contentBasedFilter, "minSimilarityScore", 0.1);
        ReflectionTestUtils.setField(contentBasedFilter, "maxResults", 20);

        user = User.builder().id(1L).name("Alice").email("alice@example.com").build();

        electronicsProduct = Product.builder()
                .id(1L).name("Wireless Headphones").category(Category.ELECTRONICS)
                .price(BigDecimal.valueOf(99.99))
                .tags("wireless,audio,noise-cancelling")
                .averageRating(4.5).ratingCount(10L).build();

        clothingProduct = Product.builder()
                .id(2L).name("Blue Jeans").category(Category.CLOTHING)
                .price(BigDecimal.valueOf(49.99))
                .tags("denim,casual,blue")
                .averageRating(4.0).ratingCount(5L).build();

        anotherElectronicsProduct = Product.builder()
                .id(3L).name("Bluetooth Speaker").category(Category.ELECTRONICS)
                .price(BigDecimal.valueOf(79.99))
                .tags("wireless,audio,portable")
                .averageRating(4.2).ratingCount(8L).build();
    }

    @Test
    void shouldReturnEmptyListWhenNoInteractions() {
        List<ScoredProduct> result = contentBasedFilter.recommend(List.of(), Set.of());
        assertThat(result).isEmpty();
    }

    @Test
    void shouldRecommendSimilarProductsBasedOnTags() {
        // User interacted with the electronics product
        UserInteraction interaction = UserInteraction.builder()
                .user(user).product(electronicsProduct)
                .type(InteractionType.PURCHASE).build();

        // Candidate products exclude the seen one
        when(productService.findAll()).thenReturn(List.of(clothingProduct, anotherElectronicsProduct));

        List<ScoredProduct> results = contentBasedFilter.recommend(
                List.of(interaction), Set.of(electronicsProduct.getId()));

        assertThat(results).isNotEmpty();

        // anotherElectronicsProduct shares "wireless", "audio", and same category —
        // it should score higher than clothingProduct
        ScoredProduct top = results.get(0);
        assertThat(top.getProduct().getId()).isEqualTo(anotherElectronicsProduct.getId());
        assertThat(top.getScore()).isGreaterThan(0.0);
    }

    @Test
    void shouldExcludeAlreadySeenProducts() {
        UserInteraction interaction = UserInteraction.builder()
                .user(user).product(electronicsProduct)
                .type(InteractionType.VIEW).build();

        when(productService.findAll()).thenReturn(
                List.of(electronicsProduct, anotherElectronicsProduct));

        Set<Long> alreadySeen = Set.of(electronicsProduct.getId());
        List<ScoredProduct> results = contentBasedFilter.recommend(List.of(interaction), alreadySeen);

        boolean containsSeen = results.stream()
                .anyMatch(sp -> alreadySeen.contains(sp.getProduct().getId()));
        assertThat(containsSeen).isFalse();
    }

    @Test
    void shouldReturnResultsSortedDescendingByScore() {
        UserInteraction interaction = UserInteraction.builder()
                .user(user).product(electronicsProduct)
                .type(InteractionType.PURCHASE).build();

        when(productService.findAll()).thenReturn(List.of(clothingProduct, anotherElectronicsProduct));

        List<ScoredProduct> results = contentBasedFilter.recommend(
                List.of(interaction), Set.of(electronicsProduct.getId()));

        for (int i = 0; i < results.size() - 1; i++) {
            assertThat(results.get(i).getScore()).isGreaterThanOrEqualTo(results.get(i + 1).getScore());
        }
    }
}
