package org.fundacionsiervos.management.sale.repository;

import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.sale.entity.SaleLine;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface SaleLineRepository extends JpaRepository<SaleLine, Long> {
    /** Lines of one modality whose units left the stock in a sale that is still valid. */
    @Query("""
        SELECT l FROM SaleLine l JOIN FETCH l.sale s
        WHERE l.acquisitionType = :type AND s.deliveredAt IS NOT NULL
          AND s.status = org.fundacionsiervos.management.sale.entity.SaleStatus.ACTIVE
        ORDER BY s.deliveredAt, s.number, l.id
    """)
    List<SaleLine> findSoldByModality(@Param("type") AcquisitionType type);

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
