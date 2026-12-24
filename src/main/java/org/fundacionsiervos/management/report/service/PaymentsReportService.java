package org.fundacionsiervos.management.report.service;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.report.dto.PaymentLineDTO;
import org.fundacionsiervos.management.sale.entity.*;
import org.fundacionsiervos.management.sale.repository.SalePaymentRepository;
import org.fundacionsiervos.management.sale.repository.SaleRepository;
import org.fundacionsiervos.management.sale.repository.SaleReturnRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Money in and out of the cash box and the accounts, each on the day it moved. */
@Service
@RequiredArgsConstructor
public class PaymentsReportService {
    private final SalePaymentRepository salePaymentRepository;
    private final SaleReturnRepository saleReturnRepository;
    private final SaleRepository saleRepository;

    @Transactional(readOnly = true)
    public List<PaymentLineDTO> received(LocalDate from, LocalDate to) {
        List<PaymentLineDTO> lines = new ArrayList<>();
        salePaymentRepository.findReceived(from, to).forEach(p -> lines.add(line("P" + p.getId(), p.getId(), p.getDate(),
                p.getMethod(), p.getAmount(), p.getBankAccount(), p.getReferenceNumber(), p.getReceiptName() != null,
                p.getSale(), false)));
        saleReturnRepository.findRefunds(from, to).forEach(r -> lines.add(line("R" + r.getId(), null, r.getDate(),
                r.getRefundMethod(), r.getRefund().negate(), r.getBankAccount(), null, false, r.getSale(), true)));
        saleRepository.findCancelRefunds(from.atStartOfDay(), to.plusDays(1).atStartOfDay()).forEach(s -> lines.add(line(
                "C" + s.getId(), null, s.getCancelledAt().toLocalDate(), s.getCancelRefundMethod(),
                s.getCancelRefund().negate(), s.getCancelRefundAccount(), null, false, s, true)));
        lines.sort(Comparator.comparing(PaymentLineDTO::date).thenComparing(PaymentLineDTO::saleNumber));
        return lines;
    }

    private PaymentLineDTO line(String key, Long paymentId, LocalDate date, PaymentMethod method, BigDecimal amount,
                                BankAccount account, String reference, boolean hasReceipt, Sale sale, boolean refund) {
        return new PaymentLineDTO(key, paymentId, date, method, amount, account == null ? null : account.getId(),
                account == null ? null : account.getNumber(), reference, hasReceipt, sale.getId(), sale.getNumber(),
                sale.getCustomer().getName(), refund);
    }
}
