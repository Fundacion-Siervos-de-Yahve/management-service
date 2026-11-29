package org.fundacionsiervos.management.product.repository;

import org.fundacionsiervos.management.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    boolean existsBySupplierCategorySupplierIdAndCode(Long supplierId, String code);

    boolean existsBySku(String sku);

    @Query("SELECT MAX(CAST(p.code AS int)) FROM Product p WHERE p.supplierCategory.supplier.id = :supplierId")
    Integer findMaxNumericCodeBySupplierId(@Param("supplierId") Long supplierId);

    @Query("SELECT MAX(p.id) FROM Product p")
    Long findMaxId();
}

