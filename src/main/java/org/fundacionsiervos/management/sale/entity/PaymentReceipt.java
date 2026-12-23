package org.fundacionsiervos.management.sale.entity;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.hibernate.Length;

@Entity
@Getter
@AllArgsConstructor
@Table(name = "payment_receipts")
public class PaymentReceipt {
    @Id
    @Column(name = "payment_id")
    private Long paymentId;

    @Column(nullable = false, length = Length.LONG32, columnDefinition = "MEDIUMBLOB")
    private byte[] content;

    protected PaymentReceipt() {}
}
