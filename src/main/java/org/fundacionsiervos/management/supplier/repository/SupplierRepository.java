package org.fundacionsiervos.management.supplier.repository;

import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SupplierRepository extends JpaRepository <Supplier, Long> {
    Optional<Supplier> findByCode(String code);
    boolean existsByCode(String code);

    @Query(value = """
        SELECT MAX(CAST(SUBSTRING(code, 3) AS UNSIGNED))
        FROM suppliers
        WHERE code REGEXP '^PR[0-9]+$'
        """, nativeQuery = true)
    Integer findMaxNumericCode();
}
