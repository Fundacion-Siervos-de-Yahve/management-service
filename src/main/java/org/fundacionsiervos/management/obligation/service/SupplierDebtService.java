package org.fundacionsiervos.management.obligation.service;

import org.fundacionsiervos.management.common.audit.CurrentUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.obligation.dto.SupplierDebtDTO;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.sale.entity.SaleLine;
import org.fundacionsiervos.management.sale.exception.SaleRuleException;
import org.fundacionsiervos.management.sale.repository.SaleLineRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierDebtService {
    private final SaleLineRepository saleLineRepository;
    private final ProductRepository productRepository;
    private final Clock clock;

    /** A debt is born when consigned units leave with a sale, for the cost agreed, not the sale price. */
    @Transactional(readOnly = true)
    public List<SupplierDebtDTO> findAll(boolean includePaid) {
        Map<Long, Product> products = productRepository.findAllWithDetails().stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        return saleLineRepository.findSoldByModality(AcquisitionType.GYE_CONSIGNACION).stream()
                .filter(line -> line.getQuantity() > line.getReturnedQuantity())
                .filter(line -> includePaid || line.getSupplierPaidDate() == null)
                .map(line -> toDto(line, products.get(line.getProductId())))
                .toList();
    }

    @Transactional
    public void pay(List<Long> lineIds, LocalDate date) {
        LocalDate day = date != null ? date : LocalDate.now(clock);
        if (day.isAfter(LocalDate.now(clock))) {
            throw new SaleRuleException("La fecha del pago no puede ser futura");
        }
        Map<Long, SaleLine> debts = saleLineRepository.findSoldByModality(AcquisitionType.GYE_CONSIGNACION).stream()
                .collect(Collectors.toMap(SaleLine::getId, Function.identity()));
        for (Long id : lineIds) {
            SaleLine line = debts.get(id);
            if (line == null) {
                throw new SaleRuleException("No existe una obligación para la línea " + id);
            }
            if (line.getSupplierPaidDate() != null) {
                throw new SaleRuleException("Esa obligación ya está pagada");
            }
            line.setSupplierPaidDate(day);
            line.setSupplierPaidBy(CurrentUser.username().orElse(null));
        }
        log.info("Supplier debts paid: lines={}, date={}", lineIds, day);
    }

    private SupplierDebtDTO toDto(SaleLine line, Product product) {
        int quantity = line.getQuantity() - line.getReturnedQuantity();
        BigDecimal unitCost = line.getUnitCost() == null ? BigDecimal.ZERO : line.getUnitCost();
        return new SupplierDebtDTO(line.getId(), product.getSupplier().getId(), product.getSupplier().getCode(),
                product.getSupplier().getName(), line.getSale().getId(), line.getSale().getNumber(),
                line.getSale().getDeliveredAt(), line.getFullCode(), line.getName(), line.getVariant(), quantity,
                unitCost.multiply(BigDecimal.valueOf(quantity)), line.getSupplierPaidDate(), line.getSupplierPaidBy());
    }
}
