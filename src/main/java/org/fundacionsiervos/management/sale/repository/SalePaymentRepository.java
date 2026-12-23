package org.fundacionsiervos.management.sale.repository;

import org.fundacionsiervos.management.sale.entity.SalePayment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SalePaymentRepository extends JpaRepository<SalePayment, Long> {}
