package org.fundacionsiervos.management.inventory.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import org.fundacionsiervos.management.product.entity.AcquisitionType;

import java.math.BigDecimal;

@Entity
@Getter
@Builder
@AllArgsConstructor(access = AccessLevel.PRIVATE)
@Table(name = "inventory_closing_lines")
public class InventoryClosingLine {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "closing_id", nullable = false, updatable = false)
    private InventoryClosing closing;

    @Column(name = "product_id", nullable = false, updatable = false)
    private Long productId;

    @Column(name = "supplier_code", nullable = false, length = 20, updatable = false)
    private String supplierCode;

    @Column(name = "supplier_name", nullable = false, length = 150, updatable = false)
    private String supplierName;

    @Column(name = "full_code", nullable = false, length = 60, updatable = false)
    private String fullCode;

    @Column(nullable = false, length = 150, updatable = false)
    private String name;

    @Column(length = 150, updatable = false)
    private String variant;

    @Enumerated(EnumType.STRING)
    @Column(name = "acquisition_type", nullable = false, length = 30, updatable = false)
    private AcquisitionType acquisitionType;

    @Column(nullable = false, updatable = false)
    private long quantity;

    @Column(name = "total_value", nullable = false, precision = 14, scale = 2, updatable = false)
    private BigDecimal value;

    protected InventoryClosingLine() {}

    void attachTo(InventoryClosing owner) {
        this.closing = owner;
    }
}
