package com.petcore.repository;

import com.petcore.entity.Order;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {
    List<Order> findByUserUserIdOrderByCreatedAtDesc(Long userId);
    List<Order> findByStatus(String status);

    @Query("SELECT COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.createdAt BETWEEN :startDate AND :endDate AND o.status = 'COMPLETED'")
    Double getRevenueByDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    long countByStatus(String status);

    @Query("SELECT COUNT(DISTINCT o.user.userId) FROM Order o WHERE o.status != 'CANCELLED'")
    long countDistinctUsersWithOrders();

    @Query("SELECT o.status, COUNT(o) FROM Order o WHERE o.createdAt BETWEEN :startDate AND :endDate GROUP BY o.status")
    List<Object[]> countByStatusAndDateRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT COUNT(o) FROM Order o WHERE o.status = :status AND o.createdAt BETWEEN :startDate AND :endDate")
    long countByStatusAndDateRange(@Param("status") String status, @Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT o.createdAt FROM Order o WHERE o.status != 'CANCELLED' AND o.createdAt BETWEEN :startDate AND :endDate")
    List<LocalDateTime> findOrderDatesInRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Query("SELECT oi.product.productId, oi.product.name, SUM(oi.quantity), SUM(oi.unitPrice * oi.quantity) FROM OrderItem oi JOIN oi.order o WHERE o.status != 'CANCELLED' AND o.createdAt BETWEEN :startDate AND :endDate GROUP BY oi.product.productId, oi.product.name ORDER BY SUM(oi.quantity) DESC")
    List<Object[]> getTopSellingProductsInRange(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate, org.springframework.data.domain.Pageable pageable);

    @Query("SELECT FUNCTION('DATE', o.createdAt), COALESCE(SUM(o.totalAmount), 0) FROM Order o WHERE o.createdAt BETWEEN :startDate AND :endDate AND o.status = 'COMPLETED' GROUP BY FUNCTION('DATE', o.createdAt) ORDER BY FUNCTION('DATE', o.createdAt)")
    List<Object[]> getDailyRevenue(@Param("startDate") LocalDateTime startDate, @Param("endDate") LocalDateTime endDate);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT o FROM Order o WHERE o.orderId = :id")
    Optional<Order> findByIdWithPessimisticLock(@Param("id") Long id);

    @Query("SELECT o.orderId FROM Order o WHERE o.paymentStatus = 'UNPAID' AND o.paymentMethod = 'BANK_TRANSFER' AND o.status = 'PENDING' AND o.customerConfirmedAt IS NULL AND o.createdAt < :deadline")
    List<Long> findExpiredBankTransferOrderIds(@Param("deadline") LocalDateTime deadline);

    @Query("SELECT o.orderId FROM Order o WHERE o.status = 'PENDING' AND o.createdAt < :deadline")
    List<Long> findExpiredPendingOrderIds(@Param("deadline") LocalDateTime deadline);

    @Query("SELECT o FROM Order o WHERE o.paymentMethod = 'BANK_TRANSFER' ORDER BY CASE WHEN o.customerConfirmedAt IS NOT NULL AND o.paymentStatus = 'UNPAID' THEN 0 ELSE 1 END, o.createdAt DESC")
    List<Order> findAllBankTransferOrdersSorted();
}
