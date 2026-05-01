package com.ecommerce.recommendation.domain.product;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findByCategory(Category category);

    @Query("SELECT p FROM Product p WHERE p.id != :excludeId AND p.category = :category ORDER BY p.averageRating DESC")
    List<Product> findByCategoryExcluding(@Param("category") Category category,
                                           @Param("excludeId") Long excludeId);

    @Query("SELECT p FROM Product p WHERE p.id IN :ids")
    List<Product> findAllByIds(@Param("ids") List<Long> ids);

    @Query("SELECT p FROM Product p WHERE p.averageRating >= :minRating ORDER BY p.averageRating DESC")
    List<Product> findTopRated(@Param("minRating") Double minRating);
}
