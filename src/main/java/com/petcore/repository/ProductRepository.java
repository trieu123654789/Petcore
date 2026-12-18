package com.petcore.repository;

import com.petcore.entity.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    Optional<Product> findByName(String name);
    List<Product> findByStatusAndNameContainingIgnoreCase(String status, String keyword);
    List<Product> findByStatusAndCategoryCategoryId(String status, Long categoryId);
    List<Product> findByStatusAndTargetSpecies(String status, String species);
    List<Product> findByStatusAndTargetSpeciesIn(String status, List<String> species);
    List<Product> findByStatusAndStockQuantityLessThan(String status, int threshold);
    List<Product> findByStatus(String status);

    long countByStatus(String status);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.productId = :id")
    Optional<Product> findByIdWithPessimisticLock(@Param("id") Long id);

    @Query("SELECT p FROM Product p WHERE p.status = 'ACTIVE' AND (:keyword IS NULL OR LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%'))) AND (:categoryId IS NULL OR p.category.categoryId = :categoryId) AND (:brandId IS NULL OR p.brand.brandId = :brandId) AND (:species IS NULL OR p.targetSpecies = :species OR p.targetSpecies = 'BOTH') AND (:minPrice IS NULL OR p.price >= :minPrice) AND (:maxPrice IS NULL OR p.price <= :maxPrice)")
    List<Product> searchActive(@Param("keyword") String keyword,
                               @Param("categoryId") Long categoryId,
                               @Param("brandId") Long brandId,
                               @Param("species") String species,
                               @Param("minPrice") java.math.BigDecimal minPrice,
                               @Param("maxPrice") java.math.BigDecimal maxPrice);

    @Query("SELECT p FROM Product p WHERE p.status = :status AND LOWER(p.category.name) LIKE LOWER(CONCAT('%', :categoryName, '%')) AND p.targetSpecies IN :species")
    List<Product> searchByCategoryAndSpecies(@Param("status") String status,
                                             @Param("categoryName") String categoryName,
                                             @Param("species") List<String> species);
}
    