package org.fundacionsiervos.management.sale.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.fundacionsiervos.management.product.entity.AcquisitionType;

import java.math.BigDecimal;

/** Article data is copied so the note does not change when the catalog does. */
@Entity
@Getter
@Setter
@Table(name = "sale_lines")
public class SaleLine {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;

    @Column(name = "product_id")
    private Long productId;

    @Column(name = "full_code", nullable = false, length = 60)
    private String fullCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 150)
    private String variant;

    @Enumerated(EnumType.STRING)
    @Column(name = "acquisition_type", length = 30)
    private AcquisitionType acquisitionType;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    /** PEPS cost of the units when they left the stock; null while they have not. */
    @Column(name = "unit_cost", precision = 10, scale = 2)
    private BigDecimal unitCost;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(name = "returned_quantity", nullable = false)
    private int returnedQuantity;

    @Column(name = "supplier_paid_date")
    private java.time.LocalDate supplierPaidDate;

    @Column(name = "supplier_paid_amount", precision = 12, scale = 2)
    private BigDecimal supplierPaidAmount;

    @Column(name = "supplier_paid_by", length = 50)
    private String supplierPaidBy;
}
