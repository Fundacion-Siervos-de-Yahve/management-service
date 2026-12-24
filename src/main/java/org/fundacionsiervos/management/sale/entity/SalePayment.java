package org.fundacionsiervos.management.sale.entity;

import org.fundacionsiervos.management.common.audit.CreatedByUser;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Getter
@Setter
@Table(name = "sale_payments")
public class SalePayment extends CreatedByUser {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sale_id", nullable = false)
    private Sale sale;

    @Column(name = "payment_date", nullable = false)
    private LocalDate date;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PaymentMethod method;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "bank_account_id")
    private BankAccount bankAccount;

    @Column(name = "reference_number", length = 40)
    private String referenceNumber;

    @Column(name = "receipt_name", length = 150)
    private String receiptName;

    /** Where the file is inside the receipts folder. */
    @Column(name = "receipt_file", length = 100)
    private String receiptFile;

    @Column(name = "receipt_type", length = 100)
    private String receiptType;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
