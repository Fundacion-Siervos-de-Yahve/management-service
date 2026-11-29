package org.fundacionsiervos.management.supplier.repository;

import org.fundacionsiervos.management.supplier.entity.SupplierCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface SupplierCategoryRepository extends JpaRepository<SupplierCategory, Long> {
    Optional<SupplierCategory> findBySupplierIdAndCategoryId(Long supplierId, Long categoryId);

    @Query("SELECT sc FROM SupplierCategory sc JOIN FETCH sc.supplier JOIN FETCH sc.category WHERE sc.supplier.id = :supplierId")
    List<SupplierCategory> findAllBySupplierIdWithDetails(@Param("supplierId") Long supplierId);

    @Query("SELECT sc FROM SupplierCategory sc JOIN FETCH sc.supplier JOIN FETCH sc.category WHERE sc.category.id = :categoryId")
    List<SupplierCategory> findAllByCategoryIdWithDetails(@Param("categoryId") Long categoryId);
}
