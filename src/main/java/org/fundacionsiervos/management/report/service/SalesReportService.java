package org.fundacionsiervos.management.report.service;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.report.dto.SoldLineDTO;
import org.fundacionsiervos.management.sale.entity.SaleLine;
import org.fundacionsiervos.management.sale.repository.SaleLineRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SalesReportService {
    private final SaleLineRepository saleLineRepository;

    /** What left the shop between two days in valid sales. */
    @Transactional(readOnly = true)
    public List<SoldLineDTO> sold(LocalDate from, LocalDate to, Long customerId) {
        return saleLineRepository.findDelivered(from, to).stream()
                .filter(line -> customerId == null || line.getSale().getCustomer().getId().equals(customerId))
                .filter(line -> line.getQuantity() > line.getReturnedQuantity())
                .map(this::toDto)
                .toList();
    }

    private SoldLineDTO toDto(SaleLine line) {
        var sale = line.getSale();
        int quantity = line.getQuantity() - line.getReturnedQuantity();
        BigDecimal units = BigDecimal.valueOf(quantity);
        BigDecimal unitCost = line.getUnitCost() == null ? BigDecimal.ZERO : line.getUnitCost();
        BigDecimal totalCost = unitCost.multiply(units);
        BigDecimal totalSale = line.getUnitPrice().multiply(units);
        return new SoldLineDTO(line.getId(), sale.getId(), sale.getNumber(), sale.getDeliveredAt(),
                sale.getCustomer().getId(), sale.getCustomer().getCode(), sale.getCustomer().getName(),
                line.getFullCode(), line.getName(), line.getVariant(), line.getAcquisitionType(), quantity, unitCost,
                line.getUnitPrice(), totalCost, totalSale, totalSale.subtract(totalCost));
    }
}
