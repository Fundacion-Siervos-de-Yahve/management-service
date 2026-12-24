package org.fundacionsiervos.management.sale.entity;

import org.fundacionsiervos.management.common.audit.CreatedByUser;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import org.fundacionsiervos.management.customer.entity.Customer;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/** A sales note (N/V). It is not edited: a wrong one is cancelled. */
@Entity
@Getter
@Setter
@Table(name = "sales")
public class Sale extends CreatedByUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, updatable = false)
    private int number;

    @Column(name = "sale_date", nullable = false, updatable = false)
    private LocalDate saleDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false, updatable = false)
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(name = "sale_type", nullable = false, length = 10, updatable = false)
    private SaleType type;

    @Column(name = "due_date")
    private LocalDate dueDate;

    /** Day the units left the stock. */
    @Column(name = "delivered_at")
    private LocalDate deliveredAt;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private SaleStatus status;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal transport;

    @Column(name = "other_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal other;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal donation;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;

    @Column(length = 500)
    private String notes;

    @Column(name = "cancelled_at")
    private LocalDateTime cancelledAt;

    @Column(name = "cancelled_by", length = 50)
    private String cancelledBy;

    /** Money given back when the sale was cancelled. */
    @Column(name = "cancel_refund", precision = 12, scale = 2)
    private BigDecimal cancelRefund;

    @Enumerated(EnumType.STRING)
    @Column(name = "cancel_refund_method", length = 10)
    private PaymentMethod cancelRefundMethod;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "cancel_refund_account_id")
    private BankAccount cancelRefundAccount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<SaleLine> lines = new ArrayList<>();

    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<SalePayment> payments = new ArrayList<>();

    public BigDecimal getPaid() {
        return payments.stream().map(SalePayment::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @OneToMany(mappedBy = "sale", cascade = CascadeType.ALL)
    @OrderBy("id")
    private List<SaleReturn> returns = new ArrayList<>();

    public BigDecimal getRefunded() {
        return returns.stream().map(SaleReturn::getRefund).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public BigDecimal getReturnedValue() {
        return returns.stream().map(SaleReturn::getReturnedValue).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    /** What the customer still owes: what was kept minus what was paid and not given back. */
    public BigDecimal getBalance() {
        return total.subtract(getReturnedValue()).subtract(getPaid().subtract(getRefunded())).max(BigDecimal.ZERO);
    }

    public void addLine(SaleLine line) {
        line.setSale(this);
        lines.add(line);
    }
}
