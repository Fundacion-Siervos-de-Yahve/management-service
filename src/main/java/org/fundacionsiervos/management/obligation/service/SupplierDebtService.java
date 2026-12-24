package org.fundacionsiervos.management.obligation.service;

import org.fundacionsiervos.management.common.audit.CurrentUser;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.obligation.dto.SupplierCreditDTO;
import org.fundacionsiervos.management.obligation.dto.SupplierDebtDTO;
import org.fundacionsiervos.management.obligation.entity.SupplierCreditUse;
import org.fundacionsiervos.management.obligation.repository.SupplierCreditUseRepository;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.sale.entity.SaleLine;
import org.fundacionsiervos.management.sale.entity.SaleStatus;
import org.fundacionsiervos.management.sale.exception.SaleRuleException;
import org.fundacionsiervos.management.sale.repository.SaleLineRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierDebtService {
    private final SaleLineRepository saleLineRepository;
    private final ProductRepository productRepository;
    private final SupplierCreditUseRepository creditUseRepository;
    private final Clock clock;

    /**
     * A debt is born when consigned units leave with a sale, for the cost agreed, not the sale price.
     * Paid ones show what was really paid, even if the units came back later.
     */
    @Transactional(readOnly = true)
    public List<SupplierDebtDTO> findAll(boolean includePaid) {
        Map<Long, Product> products = products();
        return consignmentLines().stream()
                .filter(line -> line.getSupplierPaidDate() == null ? owed(line).signum() > 0 : includePaid)
                .map(line -> toDto(line, products.get(line.getProductId())))
                .toList();
    }

    /** What each supplier owes back: paid for units that returned, minus what was already taken off. */
    @Transactional(readOnly = true)
    public List<SupplierCreditDTO> credits() {
        Map<Long, Product> products = products();
        Map<Long, BigDecimal> balances = new LinkedHashMap<>();
        Map<Long, String> names = new HashMap<>();
        for (SaleLine line : consignmentLines()) {
            var supplier = products.get(line.getProductId()).getSupplier();
            names.put(supplier.getId(), supplier.getName());
            if (line.getSupplierPaidDate() != null) {
                balances.merge(supplier.getId(), paid(line).subtract(owed(line)).max(BigDecimal.ZERO), BigDecimal::add);
            }
        }
        creditUseRepository.findAll().forEach(use ->
                balances.merge(use.getSupplierId(), use.getAmount().negate(), BigDecimal::add));
        return balances.entrySet().stream()
                .filter(entry -> entry.getValue().signum() > 0)
                .map(entry -> new SupplierCreditDTO(entry.getKey(), names.get(entry.getKey()), entry.getValue()))
                .toList();
    }

    /** Marks debts as paid. Any credit with the supplier is taken off the money handed over. */
    @Transactional
    public void pay(List<Long> lineIds, LocalDate date) {
        LocalDate day = date != null ? date : LocalDate.now(clock);
        if (day.isAfter(LocalDate.now(clock))) {
            throw new SaleRuleException("La fecha del pago no puede ser futura");
        }
        Map<Long, BigDecimal> credit = credits().stream()
                .collect(Collectors.toMap(SupplierCreditDTO::supplierId, SupplierCreditDTO::amount));
        Map<Long, Product> products = products();
        Map<Long, SaleLine> debts = consignmentLines().stream()
                .collect(Collectors.toMap(SaleLine::getId, Function.identity()));
        Map<Long, BigDecimal> due = new HashMap<>();
        for (Long id : lineIds) {
            SaleLine line = debts.get(id);
            if (line == null) {
                throw new SaleRuleException("No existe una obligación para la línea " + id);
            }
            if (line.getSupplierPaidDate() != null) {
                throw new SaleRuleException("Esa obligación ya está pagada");
            }
            BigDecimal amount = owed(line);
            if (amount.signum() == 0) {
                throw new SaleRuleException("No se debe nada por " + line.getName());
            }
            line.setSupplierPaidDate(day);
            line.setSupplierPaidBy(CurrentUser.username().orElse(null));
            line.setSupplierPaidAmount(amount);
            due.merge(products.get(line.getProductId()).getSupplier().getId(), amount, BigDecimal::add);
        }
        due.forEach((supplierId, amount) -> {
            BigDecimal used = credit.getOrDefault(supplierId, BigDecimal.ZERO).min(amount);
            if (used.signum() > 0) {
                creditUseRepository.save(new SupplierCreditUse(supplierId, used, day));
            }
        });
        log.info("Supplier debts paid: lines={}, date={}", lineIds, day);
    }

    private Map<Long, Product> products() {
        return productRepository.findAllWithDetails().stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));
    }

    private List<SaleLine> consignmentLines() {
        return saleLineRepository.findDeliveredByModality(AcquisitionType.GYE_CONSIGNACION);
    }

    /** Nothing is owed for a cancelled sale or for returned units. */
    private static BigDecimal owed(SaleLine line) {
        if (line.getSale().getStatus() == SaleStatus.CANCELLED) {
            return BigDecimal.ZERO;
        }
        BigDecimal unitCost = line.getUnitCost() == null ? BigDecimal.ZERO : line.getUnitCost();
        return unitCost.multiply(BigDecimal.valueOf(line.getQuantity() - line.getReturnedQuantity()));
    }

    private static BigDecimal paid(SaleLine line) {
        return line.getSupplierPaidAmount() == null ? BigDecimal.ZERO : line.getSupplierPaidAmount();
    }

    private SupplierDebtDTO toDto(SaleLine line, Product product) {
        boolean isPaid = line.getSupplierPaidDate() != null;
        int quantity = line.getQuantity() - line.getReturnedQuantity();
        return new SupplierDebtDTO(line.getId(), product.getSupplier().getId(), product.getSupplier().getCode(),
                product.getSupplier().getName(), line.getSale().getId(), line.getSale().getNumber(),
                line.getSale().getDeliveredAt(), line.getFullCode(), line.getName(), line.getVariant(), quantity,
                isPaid ? paid(line) : owed(line), line.getSupplierPaidDate(), line.getSupplierPaidBy());
    }
}
