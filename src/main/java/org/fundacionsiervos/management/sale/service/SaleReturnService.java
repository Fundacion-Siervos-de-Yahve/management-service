package org.fundacionsiervos.management.sale.service;

import org.fundacionsiervos.management.sale.SaleReference;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.inventory.entity.MovementReason;
import org.fundacionsiervos.management.inventory.service.DocumentNumberService;
import org.fundacionsiervos.management.inventory.service.PeriodGuard;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.sale.dto.SaleResponseDTO;
import org.fundacionsiervos.management.sale.dto.SaleReturnRequestDTO;
import org.fundacionsiervos.management.sale.entity.*;
import org.fundacionsiervos.management.sale.exception.SaleRuleException;
import org.fundacionsiervos.management.sale.repository.SaleReturnRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;

@Slf4j
@Service
@RequiredArgsConstructor
public class SaleReturnService {
    private final SaleService saleService;
    private final SaleReturnRepository returnRepository;
    private final ProductRepository productRepository;
    private final SaleStockService saleStock;
    private final DocumentNumberService documentNumbers;
    private final PaymentService paymentService;
    private final PeriodGuard periodGuard;
    private final Clock clock;

    /** The units go back to the stock at the cost they left with, and the money given back is noted. */
    @Transactional
    public SaleResponseDTO register(Long saleId, SaleReturnRequestDTO request) {
        Sale sale = saleService.get(saleId);
        if (sale.getStatus() == SaleStatus.CANCELLED || sale.getDeliveredAt() == null) {
            throw new SaleRuleException("Solo se devuelve mercadería entregada de una venta vigente");
        }
        LocalDate date = request.date();
        if (date.isAfter(LocalDate.now(clock)) || date.isBefore(sale.getDeliveredAt())) {
            throw new SaleRuleException("La fecha de la devolución debe estar entre la entrega y hoy");
        }
        periodGuard.assertOpen(date);
        if (request.lines().stream().map(SaleReturnRequestDTO.Line::lineId).distinct().count() != request.lines().size()) {
            throw new SaleRuleException("Un artículo no puede repetirse en más de una línea");
        }

        String code = null;
        BigDecimal returnedValue = BigDecimal.ZERO;
        for (SaleReturnRequestDTO.Line item : request.lines()) {
            SaleLine line = sale.getLines().stream().filter(l -> l.getId().equals(item.lineId())).findFirst()
                    .orElseThrow(() -> new SaleRuleException("El artículo no pertenece a esta venta"));
            int left = line.getQuantity() - line.getReturnedQuantity();
            if (item.quantity() > left) {
                throw new SaleRuleException("De " + line.getName() + " solo se pueden devolver " + left);
            }
            // A service has no units to put back.
            if (line.getProductId() != null) {
                Product product = productRepository.findById(line.getProductId())
                        .orElseThrow(() -> new ProductNotFoundException(line.getProductId()));
                code = code != null ? code : documentNumbers.next(DocumentNumberService.ENTRY_PREFIX, date);
                saleStock.takeBack(product, item.quantity(), date, MovementReason.CUSTOMER_RETURN, line.getUnitCost(),
                        "Devolución " + SaleReference.of(sale.getNumber()), code);
            }
            line.setReturnedQuantity(line.getReturnedQuantity() + item.quantity());
            returnedValue = returnedValue.add(line.getUnitPrice().multiply(BigDecimal.valueOf(item.quantity())));
        }

        BigDecimal refund = request.refund() == null ? BigDecimal.ZERO : request.refund();
        BigDecimal refundable = sale.getPaid().subtract(sale.getRefunded()).min(returnedValue);
        if (refund.compareTo(refundable) > 0) {
            throw new SaleRuleException("Solo se puede devolver hasta $" + refundable);
        }
        SaleReturn saleReturn = new SaleReturn();
        saleReturn.setSale(sale);
        saleReturn.setDate(date);
        saleReturn.setRefund(refund);
        if (refund.signum() > 0) {
            saleReturn.setBankAccount(paymentService.refundAccount(request.refundMethod(), request.bankAccountId()));
            saleReturn.setRefundMethod(request.refundMethod());
        }
        saleReturn.setReturnedValue(returnedValue);
        saleReturn.setNotes(request.notes() == null || request.notes().isBlank() ? null : request.notes().trim());
        sale.getReturns().add(returnRepository.save(saleReturn));
        log.info("Return registered: sale number={}, value={}, refund={}", sale.getNumber(), returnedValue, refund);
        return SaleResponseDTO.from(sale);
    }
}
