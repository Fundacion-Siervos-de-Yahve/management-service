package org.fundacionsiervos.management.sale.repository;

import org.fundacionsiervos.management.sale.entity.PaymentReceipt;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PaymentReceiptRepository extends JpaRepository<PaymentReceipt, Long> {}
