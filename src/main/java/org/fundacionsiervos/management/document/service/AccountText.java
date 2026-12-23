package org.fundacionsiervos.management.document.service;

import org.fundacionsiervos.management.sale.entity.BankAccount;

/** How the foundation's documents name each of its accounts. */
final class AccountText {
    private static final String SAVINGS_MARK = "ahorro";

    private AccountText() {}

    static String describe(BankAccount account) {
        return account.getName().toLowerCase().contains(SAVINGS_MARK)
                ? "Transferencia a la cta. ah. " + account.getNumber()
                : "Depósito o transferencia a la cta. cte. " + account.getNumber();
    }
}
