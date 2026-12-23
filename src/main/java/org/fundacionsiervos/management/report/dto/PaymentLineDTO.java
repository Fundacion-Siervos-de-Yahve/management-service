package org.fundacionsiervos.management.report.dto;

import org.fundacionsiervos.management.sale.entity.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDate;

public record PaymentLineDTO(
        Long paymentId,
        LocalDate date,
        PaymentMethod method,
        BigDecimal amount,
        Long bankAccountId,
        String bankAccountNumber,
        String referenceNumber,
        boolean hasReceipt,
        Long saleId,
        int saleNumber,
        String customerName
) {}
