package com.petcore.repository;

import com.petcore.entity.OrderItem;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface OrderItemRepository extends JpaRepository<OrderItem, Long> {
    List<OrderItem> findByOrderOrderId(Long orderId);

    @Query("SELECT oi.product.productId, oi.product.name, SUM(oi.quantity), SUM(oi.unitPrice * oi.quantity) FROM OrderItem oi JOIN oi.order o WHERE o.status != 'CANCELLED' AND o.createdAt BETWEEN :startDate AND :endDate GROUP BY oi.product.productId, oi.product.name ORDER BY SUM(oi.quantity) DESC")
    List<Object[]> getTopSellingProductsAll(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate, Pageable pageable);
}
