package org.fundacionsiervos.management.product.repository;

import org.fundacionsiervos.management.product.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    boolean existsBySupplierCategorySupplierIdAndCode(Long supplierId, String code);

    @Query("SELECT MAX(CAST(p.code AS int)) FROM Product p WHERE p.supplierCategory.supplier.id = :supplierId")
    Integer findMaxNumericCodeBySupplierId(@Param("supplierId") Long supplierId);

    @Query("SELECT MAX(p.id) FROM Product p")
    Long findMaxId();

    @Query("""
        SELECT p FROM Product p
        JOIN FETCH p.supplierCategory sc
        JOIN FETCH sc.supplier
        JOIN FETCH sc.category
        ORDER BY p.id DESC
    """)
    List<Product> findAllWithDetails();

    @Query("""
        SELECT p FROM Product p
        JOIN FETCH p.supplierCategory sc
        JOIN FETCH sc.supplier
        JOIN FETCH sc.category
        WHERE p.id = :id
    """)
    Optional<Product> findByIdWithDetails(@Param("id") Long id);

    @Query("""
        SELECT p FROM Product p
        JOIN FETCH p.supplierCategory sc
        JOIN FETCH sc.supplier s
        JOIN FETCH sc.category
        WHERE s.id = :supplierId
        ORDER BY p.code ASC
    """)
    List<Product> findAllBySupplierIdWithDetails(@Param("supplierId") Long supplierId);

    @Query("""
        SELECT p FROM Product p
        JOIN FETCH p.supplierCategory sc
        JOIN FETCH sc.supplier s
        JOIN FETCH sc.category
        WHERE s.id = :supplierId AND p.code = :code
    """)
    List<Product> findAllBySupplierCategorySupplierIdAndCode(
            @Param("supplierId") Long supplierId,
            @Param("code") String code
    );

    @Query("""
        SELECT p FROM Product p
        JOIN FETCH p.supplierCategory sc
        JOIN FETCH sc.supplier
        JOIN FETCH sc.category
        WHERE p.sku IN :skus
    """)
    List<Product> findAllBySkuIn(@Param("skus") List<String> skus);

    @Query("""
    SELECT p FROM Product p
    JOIN FETCH p.supplierCategory sc
    JOIN FETCH sc.supplier
    JOIN FETCH sc.category
    WHERE p.sku = :sku
""")
    Optional<Product> findBySkuWithDetails(@Param("sku") String sku);

    @Query("""
    SELECT p FROM Product p
    JOIN FETCH p.supplierCategory sc
    JOIN FETCH sc.supplier s
    JOIN FETCH sc.category
    WHERE s.id = :supplierId
      AND p.code = :code
      AND p.sku IN :skus
""")
    List<Product> findAllBySupplierIdAndCodeAndSkuIn(
            @Param("supplierId") Long supplierId,
            @Param("code") String code,
            @Param("skus") List<String> skus
    );


    boolean existsBySupplierCategorySupplierIdAndCodeAndVariantIgnoreCase(
            Long supplierId,
            String code,
            String variant
    );
}

