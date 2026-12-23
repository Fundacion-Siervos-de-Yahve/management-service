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

    List<InventoryMovement> findByDocumentCodeOrderById(String documentCode);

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

    /**
     * Stock of every product (zero when it has no movements) up to and including {@code asOf}.
     * The modality is the one recorded on each movement, so a later change of the product type does not
     * rewrite history; a product with movements under two modalities appears once per modality.
     */
    @Query("""
        SELECT p.id AS productId, p.code AS code, c.code AS categoryCode, p.name AS name, p.variant AS variant,
               COALESCE(m.acquisitionType, p.acquisitionType) AS acquisitionType,
               s.id AS supplierId, s.code AS supplierCode, s.name AS supplierName,
               COALESCE(SUM(CASE WHEN m.direction = org.fundacionsiervos.management.inventory.entity.MovementDirection.IN
                                 THEN m.quantity ELSE -m.quantity END), 0) AS quantity
        FROM Product p
        JOIN p.supplier s
        JOIN p.category c
        LEFT JOIN InventoryMovement m ON m.product = p AND m.movementDate <= :asOf
        WHERE (:supplierId IS NULL OR s.id = :supplierId)
          AND (:acquisitionType IS NULL OR m.acquisitionType = :acquisitionType
               OR (m.id IS NULL AND p.acquisitionType = :acquisitionType))
        GROUP BY p.id, p.code, p.name, p.variant, COALESCE(m.acquisitionType, p.acquisitionType),
                 s.id, s.code, s.name, c.code
        ORDER BY s.code, c.code, LENGTH(p.code), p.code, p.variant
    """)
    List<StockAsOfRow> findStockAsOf(@Param("asOf") LocalDate asOf,
                                     @Param("supplierId") Long supplierId,
                                     @Param("acquisitionType") AcquisitionType acquisitionType);

    interface StockAsOfRow {
        Long getProductId();
        String getCode();
        String getCategoryCode();
        String getName();
        String getVariant();
        AcquisitionType getAcquisitionType();
        Long getSupplierId();
        String getSupplierCode();
        String getSupplierName();
        Long getQuantity();
    }

    /** Movements up to {@code asOf}, grouped by product in chronological order, for valuation. */
    @Query("""
        SELECT m FROM InventoryMovement m
        JOIN FETCH m.product p
        JOIN FETCH p.supplier s
        JOIN FETCH p.category c
        WHERE m.movementDate <= :asOf
          AND (:supplierId IS NULL OR s.id = :supplierId)
          AND (:acquisitionType IS NULL OR m.acquisitionType = :acquisitionType)
        ORDER BY s.code, c.code, LENGTH(p.code), p.code, p.variant, p.id, m.movementDate, m.id
    """)
    List<InventoryMovement> findForValuation(@Param("asOf") LocalDate asOf,
                                             @Param("supplierId") Long supplierId,
                                             @Param("acquisitionType") AcquisitionType acquisitionType);

    /** When the first movement was recorded, regardless of the date it was given. */
    @Query("SELECT MIN(m.createdAt) FROM InventoryMovement m")
    java.time.LocalDateTime findFirstRecordedAt();
}
