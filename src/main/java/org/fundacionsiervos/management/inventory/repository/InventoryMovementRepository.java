package org.fundacionsiervos.management.inventory.repository;

import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface InventoryMovementRepository extends JpaRepository<InventoryMovement, Long> {
    List<InventoryMovement> findAllByProductIdOrderByMovementDateAscIdAsc(Long productId);

    @Query("""
        SELECT SUM(CASE WHEN m.direction = org.fundacionsiervos.management.inventory.entity.MovementDirection.IN
                        THEN m.quantity ELSE -m.quantity END)
        FROM InventoryMovement m
        WHERE m.product.id = :productId AND (:asOf IS NULL OR m.movementDate <= :asOf)
    """)
    Long sumStock(@Param("productId") Long productId, @Param("asOf") LocalDate asOf);

    @Query("""
        SELECT m.acquisitionType AS type,
               SUM(CASE WHEN m.direction = org.fundacionsiervos.management.inventory.entity.MovementDirection.IN
                        THEN m.quantity ELSE -m.quantity END) AS total
        FROM InventoryMovement m
        WHERE m.product.id = :productId AND (:asOf IS NULL OR m.movementDate <= :asOf)
        GROUP BY m.acquisitionType
    """)
    List<StockByType> sumStockByAcquisitionType(@Param("productId") Long productId, @Param("asOf") LocalDate asOf);

    interface StockByType {
        AcquisitionType getType();
        Long getTotal();
    }
}
