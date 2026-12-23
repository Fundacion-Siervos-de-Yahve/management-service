package org.fundacionsiervos.management.sale.repository;

import org.fundacionsiervos.management.sale.entity.SaleReturn;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface SaleReturnRepository extends JpaRepository<SaleReturn, Long> {
    @Query("""
        SELECT r FROM SaleReturn r JOIN FETCH r.sale s JOIN FETCH s.customer LEFT JOIN FETCH r.bankAccount
        WHERE r.date BETWEEN :from AND :to AND r.refund > 0
    """)
    List<SaleReturn> findRefunds(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
