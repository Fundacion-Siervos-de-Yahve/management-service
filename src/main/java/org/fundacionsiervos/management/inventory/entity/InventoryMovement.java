package org.fundacionsiervos.management.inventory.entity;

import org.fundacionsiervos.management.common.audit.CreatedByUser;
import static org.fundacionsiervos.management.inventory.InventoryConstants.REFERENCE_MAX_LENGTH;

import jakarta.persistence.*;
import lombok.Builder;
import lombok.Getter;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** Immutable record of a stock change: no setters, columns are not updatable. */
@Entity
@Getter
@Table(name = "inventory_movements")
public class InventoryMovement extends CreatedByUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false, updatable = false)
    private Product product;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10, updatable = false)
    private MovementDirection direction;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30, updatable = false)
    private MovementReason reason;

    @Column(nullable = false, updatable = false)
    private Integer quantity;

    @Column(name = "movement_date", nullable = false, updatable = false)
    private LocalDate movementDate;

    @Column(length = REFERENCE_MAX_LENGTH, updatable = false)
    private String reference;

    @Column(name = "unit_cost", precision = 10, scale = 2, updatable = false)
    private BigDecimal unitCost;

    @Enumerated(EnumType.STRING)
    @Column(name = "acquisition_type", nullable = false, length = 30, updatable = false)
    private AcquisitionType acquisitionType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "related_movement_id", updatable = false)
    private InventoryMovement relatedMovement;

    /** IMC (entries) or EMC (exits) + 2-digit year + sequence; sales are identified by their N/V instead. */
    @Column(name = "document_code", length = 20, updatable = false)
    private String documentCode;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected InventoryMovement() {}

    @Builder
    private InventoryMovement(Product product, MovementDirection direction, MovementReason reason,
                              Integer quantity, LocalDate movementDate, String reference,
                              BigDecimal unitCost, AcquisitionType acquisitionType,
                              InventoryMovement relatedMovement, String documentCode) {
        if (reason != null && direction != null && !reason.allows(direction)) {
            throw new IllegalArgumentException("El motivo " + reason + " no admite la dirección " + direction);
        }
        this.product = product;
        this.direction = direction;
        this.reason = reason;
        this.quantity = quantity;
        this.movementDate = movementDate;
        this.reference = reference;
        this.unitCost = unitCost;
        // Snapshot: later changes to the product type must not rewrite history.
        this.acquisitionType = acquisitionType != null || product == null
                ? acquisitionType : product.getAcquisitionType();
        this.relatedMovement = relatedMovement;
        this.documentCode = documentCode;
        this.createdAt = LocalDateTime.now();
    }
}
