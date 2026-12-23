package org.fundacionsiervos.management.sale.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Entity
@Getter
@Setter
@Table(name = "proforma_lines")
public class ProformaLine {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "proforma_id", nullable = false)
    private Proforma proforma;

    @Column(name = "product_id", nullable = false)
    private Long productId;

    @Column(name = "full_code", nullable = false, length = 60)
    private String fullCode;

    @Column(nullable = false, length = 150)
    private String name;

    @Column(length = 150)
    private String variant;

    @Column(nullable = false)
    private int quantity;

    @Column(name = "unit_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal unitPrice;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;
}
