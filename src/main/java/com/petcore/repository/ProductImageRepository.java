package com.petcore.repository;

import com.petcore.entity.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {
    List<ProductImage> findByProductProductIdOrderBySortOrderAsc(Long productId);

    @Modifying
    @Transactional
    void deleteByProductProductId(Long productId);
}
