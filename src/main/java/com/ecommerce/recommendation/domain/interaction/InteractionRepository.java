package com.ecommerce.recommendation.domain.interaction;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InteractionRepository extends JpaRepository<UserInteraction, Long> {

    List<UserInteraction> findByUserId(Long userId);

    List<UserInteraction> findByProductId(Long productId);

    @Query("SELECT DISTINCT i.product.id FROM UserInteraction i WHERE i.user.id = :userId")
    List<Long> findProductIdsByUserId(@Param("userId") Long userId);

    /**
     * Find all users who interacted with any of the given products,
     * excluding the requesting user. Used in collaborative filtering
     * to discover similar users (neighbors).
     */
    @Query("""
            SELECT DISTINCT i.user.id FROM UserInteraction i
            WHERE i.product.id IN :productIds AND i.user.id != :excludeUserId
            """)
    List<Long> findUserIdsWhoInteractedWith(@Param("productIds") List<Long> productIds,
                                             @Param("excludeUserId") Long excludeUserId);

    @Query("SELECT i FROM UserInteraction i WHERE i.user.id IN :userIds")
    List<UserInteraction> findByUserIdIn(@Param("userIds") List<Long> userIds);

    boolean existsByUserIdAndProductId(Long userId, Long productId);
}
