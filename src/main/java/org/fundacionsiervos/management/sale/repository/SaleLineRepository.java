package org.fundacionsiervos.management.sale.repository;

import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.sale.entity.SaleLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface SaleLineRepository extends JpaRepository<SaleLine, Long> {
    /** Lines of one modality whose units left the stock, whatever happened to the sale later. */
    @Query("""
        SELECT l FROM SaleLine l JOIN FETCH l.sale s
        WHERE l.acquisitionType = :type AND s.deliveredAt IS NOT NULL
        ORDER BY s.deliveredAt, s.number, l.id
    """)
    List<SaleLine> findDeliveredByModality(@Param("type") AcquisitionType type);

    @Query("SELECT l FROM SaleLine l JOIN FETCH l.sale WHERE l.acquisitionType = :type")
    List<SaleLine> findByModality(@Param("type") AcquisitionType type);

    @Query("""
        SELECT l FROM SaleLine l JOIN FETCH l.sale s JOIN FETCH s.customer
        WHERE s.deliveredAt BETWEEN :from AND :to
          AND s.status = org.fundacionsiervos.management.sale.entity.SaleStatus.ACTIVE
        ORDER BY s.number, l.id
    """)
    List<SaleLine> findDelivered(@Param("from") LocalDate from, @Param("to") LocalDate to);
}
