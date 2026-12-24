package org.fundacionsiervos.management.sale.repository;

import org.fundacionsiervos.management.sale.entity.SalePayment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface SalePaymentRepository extends JpaRepository<SalePayment, Long> {
    /** Money received between two days. A later cancellation does not remove it: its refund is listed apart. */
    @Query("""
        SELECT p FROM SalePayment p JOIN FETCH p.sale s JOIN FETCH s.customer LEFT JOIN FETCH p.bankAccount
        WHERE p.date BETWEEN :from AND :to
        ORDER BY p.date, p.id
    """)
    List<SalePayment> findReceived(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
