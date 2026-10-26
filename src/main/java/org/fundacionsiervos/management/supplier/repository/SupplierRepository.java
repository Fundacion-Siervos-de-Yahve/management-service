package org.fundacionsiervos.management.supplier.repository;

import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

@Repository
public interface SupplierRepository extends JpaRepository <Supplier, String> {
    @Query("SELECT MAX(s.code) FROM Supplier s")
    String findMaxCode();
}
