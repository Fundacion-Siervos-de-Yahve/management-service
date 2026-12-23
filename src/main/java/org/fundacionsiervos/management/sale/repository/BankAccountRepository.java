package org.fundacionsiervos.management.sale.repository;

import org.fundacionsiervos.management.sale.entity.BankAccount;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BankAccountRepository extends JpaRepository<BankAccount, Long> {}
