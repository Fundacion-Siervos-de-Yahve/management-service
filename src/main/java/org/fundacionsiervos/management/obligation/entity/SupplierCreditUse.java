package org.fundacionsiervos.management.obligation.entity;

import jakarta.persistence.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import org.fundacionsiervos.management.common.audit.CreatedByUser;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Credit with a supplier that was taken off a payment. */
@Entity
@Table(name = "supplier_credit_uses")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class SupplierCreditUse extends CreatedByUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "supplier_id", nullable = false)
    private Long supplierId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "use_date", nullable = false)
    private LocalDate date;

    public SupplierCreditUse(Long supplierId, BigDecimal amount, LocalDate date) {
        this.supplierId = supplierId;
        this.amount = amount;
        this.date = date;
    }
}
