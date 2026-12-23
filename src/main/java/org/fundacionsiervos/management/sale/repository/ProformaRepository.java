package org.fundacionsiervos.management.sale.repository;

import org.fundacionsiervos.management.sale.entity.Proforma;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

public interface ProformaRepository extends JpaRepository<Proforma, Long> {
    @Query("SELECT p FROM Proforma p JOIN FETCH p.customer ORDER BY p.year DESC, p.number DESC")
    List<Proforma> findAllWithCustomer();
}
