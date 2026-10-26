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

    @Query("SELECT MAX(s.code) FROM Supplier s")
    String findMaxCode();
}
