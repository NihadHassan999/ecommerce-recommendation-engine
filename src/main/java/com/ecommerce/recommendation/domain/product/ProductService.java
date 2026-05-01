package com.ecommerce.recommendation.domain.product;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public List<Product> findAll() {
        return productRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Product findById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException("Product not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public List<Product> findByCategory(Category category) {
        return productRepository.findByCategory(category);
    }

    @Transactional(readOnly = true)
    public List<Product> findByCategoryExcluding(Category category, Long excludeId) {
        return productRepository.findByCategoryExcluding(category, excludeId);
    }

    @Transactional(readOnly = true)
    public List<Product> findByIds(List<Long> ids) {
        return productRepository.findAllByIds(ids);
    }

    @Transactional
    public Product create(Product product) {
        Product saved = productRepository.save(product);
        log.info("Created product id={} name={} category={}", saved.getId(), saved.getName(), saved.getCategory());
        return saved;
    }

    @Transactional
    public Product updateRating(Long productId, Double newRating) {
        Product product = findById(productId);
        long newCount = product.getRatingCount() + 1;
        double updatedAverage = (product.getAverageRating() * product.getRatingCount() + newRating) / newCount;
        product.setRatingCount(newCount);
        product.setAverageRating(updatedAverage);
        return productRepository.save(product);
    }
}
