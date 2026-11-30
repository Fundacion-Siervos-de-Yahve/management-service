package org.fundacionsiervos.management.supplier.repository;

import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface SupplierRepository extends JpaRepository <Supplier, Long> {
    boolean existsByCode(String code);

    /** Ordered by code length first so that PR100 comes after PR99 and not between PR10 and PR11. */
    @Query("SELECT s FROM Supplier s ORDER BY LENGTH(s.code), s.code")
    List<Supplier> findAllOrderedByCode();

    @Query(value = """
        SELECT MAX(CAST(SUBSTRING(code, 3) AS UNSIGNED))
        FROM suppliers
        WHERE code REGEXP '^PR[0-9]+$'
        """, nativeQuery = true)
    Integer findMaxNumericCode();
}
