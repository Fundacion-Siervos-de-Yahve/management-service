package org.fundacionsiervos.management.inventory.entity;

import org.fundacionsiervos.management.common.audit.CreatedByUser;
import jakarta.persistence.*;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** Immutable snapshot of the inventory at the end of a month. */
@Entity
@Getter
@Table(name = "inventory_closings")
public class InventoryClosing extends CreatedByUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 7, columnDefinition = "CHAR(7)", updatable = false)
    private String period;

    @Column(name = "closing_date", nullable = false, updatable = false)
    private LocalDate closingDate;

    @Column(name = "closed_at", nullable = false, updatable = false)
    private LocalDateTime closedAt;

    @Column(nullable = false, updatable = false)
    private boolean automatic;

    @Column(name = "total_quantity", nullable = false, updatable = false)
    private long totalQuantity;

    @Column(name = "total_value", nullable = false, precision = 14, scale = 2, updatable = false)
    private BigDecimal totalValue;

    @OneToMany(mappedBy = "closing", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<InventoryClosingLine> lines = new ArrayList<>();

    protected InventoryClosing() {}

    public InventoryClosing(String period, LocalDate closingDate, LocalDateTime closedAt, boolean automatic,
                            long totalQuantity, BigDecimal totalValue) {
        this.period = period;
        this.closingDate = closingDate;
        this.closedAt = closedAt;
        this.automatic = automatic;
        this.totalQuantity = totalQuantity;
        this.totalValue = totalValue;
    }

    public void addLine(InventoryClosingLine line) {
        line.attachTo(this);
        lines.add(line);
    }
}
