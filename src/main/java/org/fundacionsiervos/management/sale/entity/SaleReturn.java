package org.fundacionsiervos.management.sale.entity;

import org.fundacionsiervos.management.common.audit.CreatedByUser;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Getter
@Setter
@Table(name = "sale_returns")
public class SaleReturn extends CreatedByUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;

    @Column(name = "return_date", nullable = false)
    private LocalDate date;

    /** Money given back to the customer. */
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal refund;

    /** Price of the returned units. */
    @Column(name = "returned_value", nullable = false, precision = 12, scale = 2)
    private BigDecimal returnedValue;

    @Column(length = 500)
    private String notes;

    @Enumerated(EnumType.STRING)
    @Column(name = "refund_method", length = 10)
    private PaymentMethod refundMethod;

    /** Account the money left from, when it was a transfer. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bank_account_id")
    private BankAccount bankAccount;
}
