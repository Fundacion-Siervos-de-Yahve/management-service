package org.fundacionsiervos.management.sale.repository;

import org.fundacionsiervos.management.sale.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface SaleRepository extends JpaRepository<Sale, Long> {
    @Query("SELECT MAX(s.number) FROM Sale s")
    Integer findMaxNumber();

    @Query("SELECT s FROM Sale s JOIN FETCH s.customer ORDER BY s.number DESC")
    List<Sale> findAllWithCustomer();
}
