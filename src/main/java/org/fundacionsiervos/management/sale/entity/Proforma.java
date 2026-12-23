package org.fundacionsiervos.management.sale.entity;

import org.fundacionsiervos.management.common.audit.ModifiedByUser;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.fundacionsiervos.management.customer.entity.Customer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** A quotation: it neither reserves stock nor guarantees prices. */
@Entity
@Getter
@Setter
@Table(name = "proformas")
public class Proforma extends ModifiedByUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, updatable = false)
    private int number;

    @Column(name = "proforma_year", nullable = false, updatable = false)
    private int year;

    @Column(name = "proforma_date", nullable = false)
    private LocalDate date;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal transport;

    @Column(name = "other_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal other;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(length = 500)
    private String notes;

    /** Sale made from this proforma, if any. */
    @Column(name = "sale_id")
    private Long saleId;

    @OneToMany(mappedBy = "proforma", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<ProformaLine> lines = new ArrayList<>();
}
