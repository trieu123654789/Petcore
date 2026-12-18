package com.petcore.repository;

import com.petcore.entity.ProductReview;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ProductReviewRepository extends JpaRepository<ProductReview, Long> {
    List<ProductReview> findByProductProductIdAndStatusOrderByCreatedAtDesc(Long productId, String status);
    List<ProductReview> findByProductProductIdOrderByCreatedAtDesc(Long productId);
    List<ProductReview> findByStatusOrderByCreatedAtDesc(String status);
    List<ProductReview> findAllByOrderByCreatedAtDesc();

    @Query("SELECT COALESCE(AVG(r.rating), 0) FROM ProductReview r WHERE r.product.productId = :productId AND r.status = 'APPROVED'")
    Double getAverageRatingByProductId(@Param("productId") Long productId);

    @Query("SELECT COUNT(r) FROM ProductReview r WHERE r.product.productId = :productId AND r.status = 'APPROVED'")
    long countApprovedByProductId(@Param("productId") Long productId);

    boolean existsByUserUserIdAndProductProductIdAndStatus(Long userId, Long productId, String status);
}
