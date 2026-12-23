package org.fundacionsiervos.management.sale.dto;

import org.fundacionsiervos.management.sale.entity.BankAccount;

public record BankAccountDTO(Long id, String name, String number) {
    public static BankAccountDTO from(BankAccount a) {
        return new BankAccountDTO(a.getId(), a.getName(), a.getNumber());
    }
}
