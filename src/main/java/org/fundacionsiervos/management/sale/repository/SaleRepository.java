package org.fundacionsiervos.management.sale.repository;

import org.fundacionsiervos.management.sale.entity.Sale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface SaleRepository extends JpaRepository<Sale, Long> {
    /** Units kept for payment plans that are still being paid. */
    @Query("""
        SELECT COALESCE(SUM(l.quantity), 0) FROM SaleLine l
        WHERE l.productId = :productId AND l.sale.deliveredAt IS NULL
          AND l.sale.status = org.fundacionsiervos.management.sale.entity.SaleStatus.ACTIVE
    """)
    long reservedQuantity(@Param("productId") Long productId);

    @Query("""
        SELECT l.productId AS productId, SUM(l.quantity) AS quantity FROM SaleLine l
        WHERE l.productId IS NOT NULL AND l.sale.deliveredAt IS NULL
          AND l.sale.status = org.fundacionsiervos.management.sale.entity.SaleStatus.ACTIVE
        GROUP BY l.productId
    """)
    List<Reserved> findReserved();

    interface Reserved {
        Long getProductId();
        Long getQuantity();
    }

    @Query("SELECT MAX(s.number) FROM Sale s")
    Integer findMaxNumber();

    @Query("SELECT s FROM Sale s JOIN FETCH s.customer ORDER BY s.number DESC")
    List<Sale> findAllWithCustomer();

    @Query("""
        SELECT s FROM Sale s JOIN FETCH s.customer LEFT JOIN FETCH s.cancelRefundAccount
        WHERE s.cancelledAt >= :from AND s.cancelledAt < :to AND s.cancelRefund > 0
    """)
    List<Sale> findCancelRefunds(@Param("from") java.time.LocalDateTime from, @Param("to") java.time.LocalDateTime to);
}
