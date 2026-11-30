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
    boolean existsBySupplierIdAndCategoryIdAndCode(Long supplierId, Long categoryId, String code);

    boolean existsBySupplierIdAndCategoryIdAndCodeAndVariantIgnoreCase(
            Long supplierId, Long categoryId, String code, String variant);

    /** Article numbers already used by a supplier within a category. */
    @Query("SELECT p.code FROM Product p WHERE p.supplier.id = :supplierId AND p.category.id = :categoryId")
    List<String> findCodesBySupplierIdAndCategoryId(@Param("supplierId") Long supplierId,
                                                    @Param("categoryId") Long categoryId);

    @Query("""
        SELECT p FROM Product p
        JOIN FETCH p.supplier s
        JOIN FETCH p.category c
        ORDER BY s.code, c.code, LENGTH(p.code), p.code, p.variant
    """)
    List<Product> findAllWithDetails();

    @Query("""
        SELECT p FROM Product p
        JOIN FETCH p.supplier
        JOIN FETCH p.category
        WHERE p.id = :id
    """)
    Optional<Product> findByIdWithDetails(@Param("id") Long id);

    @Query("""
        SELECT p FROM Product p
        JOIN FETCH p.supplier s
        JOIN FETCH p.category c
        WHERE p.supplier.id = :supplierId
        ORDER BY c.code, LENGTH(p.code), p.code, p.variant
    """)
    List<Product> findAllBySupplierIdWithDetails(@Param("supplierId") Long supplierId);

    @Query("""
        SELECT p FROM Product p
        JOIN FETCH p.supplier
        JOIN FETCH p.category
        WHERE p.supplier.id = :supplierId AND p.category.id = :categoryId AND p.code = :code
        ORDER BY p.variant
    """)
    List<Product> findAllBySupplierIdAndCategoryIdAndCode(
            @Param("supplierId") Long supplierId,
            @Param("categoryId") Long categoryId,
            @Param("code") String code
    );

    @Query("""
        SELECT p FROM Product p
        JOIN FETCH p.supplier
        JOIN FETCH p.category
        WHERE p.supplier.id = :supplierId AND p.category.id = :categoryId AND p.code = :code AND p.id IN :ids
    """)
    List<Product> findAllBySupplierIdAndCategoryIdAndCodeAndIdIn(
            @Param("supplierId") Long supplierId,
            @Param("categoryId") Long categoryId,
            @Param("code") String code,
            @Param("ids") List<Long> ids
    );

    /**
     * Products whose name contains the given text (pattern already escaped with {@code !}).
     * Case and accent insensitivity comes from the MySQL column collation.
     */
    @Query("""
        SELECT p FROM Product p
        JOIN FETCH p.supplier s
        JOIN FETCH p.category c
        WHERE (:supplierId IS NULL OR s.id = :supplierId)
          AND p.name LIKE :pattern ESCAPE '!'
        ORDER BY p.name, s.code, c.code, LENGTH(p.code), p.code, p.variant
    """)
    List<Product> searchByName(@Param("supplierId") Long supplierId, @Param("pattern") String pattern);
}
