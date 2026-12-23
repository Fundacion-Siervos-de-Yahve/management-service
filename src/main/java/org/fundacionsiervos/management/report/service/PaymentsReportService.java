package org.fundacionsiervos.management.report.service;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.report.dto.PaymentLineDTO;
import org.fundacionsiervos.management.sale.entity.SalePayment;
import org.fundacionsiervos.management.sale.repository.SalePaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PaymentsReportService {
    private final SalePaymentRepository salePaymentRepository;

    @Transactional(readOnly = true)
    public List<PaymentLineDTO> received(LocalDate from, LocalDate to) {
        return salePaymentRepository.findReceived(from, to).stream().map(this::toDto).toList();
    }

    private PaymentLineDTO toDto(SalePayment p) {
        var account = p.getBankAccount();
        return new PaymentLineDTO(p.getId(), p.getDate(), p.getMethod(), p.getAmount(),
                account == null ? null : account.getId(), account == null ? null : account.getNumber(),
                p.getReferenceNumber(), p.getReceiptName() != null, p.getSale().getId(), p.getSale().getNumber(),
                p.getSale().getCustomer().getName());
    }
}
