package org.fundacionsiervos.management.sale.repository;

import org.fundacionsiervos.management.sale.entity.PaymentReceipt;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;

/** Receipts kept inside the database before they moved to a folder. */
public interface PaymentReceiptRepository extends JpaRepository<PaymentReceipt, Long> {
    @Query("SELECT r.paymentId FROM PaymentReceipt r")
    List<Long> findAllIds();
}
