package org.fundacionsiervos.management.sale.dto;

import org.fundacionsiervos.management.sale.entity.PaymentMethod;
import org.fundacionsiervos.management.sale.entity.SalePayment;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentResponseDTO(
        Long id,
        LocalDate date,
        PaymentMethod method,
        BigDecimal amount,
        BankAccountDTO bankAccount,
        String referenceNumber,
        String receiptName,
        String createdBy
) {
    public static PaymentResponseDTO from(SalePayment p) {
        return new PaymentResponseDTO(p.getId(), p.getDate(), p.getMethod(), p.getAmount(),
                p.getBankAccount() == null ? null : BankAccountDTO.from(p.getBankAccount()),
                p.getReferenceNumber(), p.getReceiptName(), p.getCreatedBy());
    }
}
