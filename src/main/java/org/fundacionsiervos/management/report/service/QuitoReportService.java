package org.fundacionsiervos.management.report.service;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.common.code.ProductCodes;
import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.report.dto.QuitoReportDTO;
import org.fundacionsiervos.management.sale.entity.SaleLine;
import org.fundacionsiervos.management.sale.repository.SaleLineRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class QuitoReportService {
    private static final String SALE_REFERENCE_MARK = "N/V ";

    private final InventoryMovementRepository movementRepository;
    private final SaleLineRepository saleLineRepository;

    @Transactional(readOnly = true)
    public QuitoReportDTO report(YearMonth month) {
        LocalDate start = month.atDay(1);
        Map<String, BigDecimal> prices = saleLineRepository.findByModality(AcquisitionType.QUITO).stream()
                .collect(Collectors.toMap(l -> key(l.getSale().getNumber(), l.getProductId()), SaleLine::getUnitPrice,
                        (a, b) -> a));
        Map<Product, List<InventoryMovement>> byProduct = movementRepository
                .findForValuation(month.atEndOfMonth(), null, AcquisitionType.QUITO).stream()
                .collect(Collectors.groupingBy(InventoryMovement::getProduct, LinkedHashMap::new, Collectors.toList()));

        List<QuitoReportDTO.Row> rows = new ArrayList<>();
        byProduct.forEach((product, movements) -> {
            int initial = 0;
            int entries = 0;
            int exits = 0;
            int sold = 0;
            BigDecimal soldValue = BigDecimal.ZERO;
            for (InventoryMovement m : movements) {
                int signed = m.getDirection() == MovementDirection.IN ? m.getQuantity() : -m.getQuantity();
                if (m.getMovementDate().isBefore(start)) {
                    initial += signed;
                    continue;
                }
                Integer saleNumber = saleNumberOf(m);
                if (saleNumber != null) {
                    sold -= signed;
                    BigDecimal price = prices.getOrDefault(key(saleNumber, product.getId()), BigDecimal.ZERO);
                    soldValue = soldValue.subtract(price.multiply(BigDecimal.valueOf(signed)));
                } else if (signed > 0) {
                    entries += signed;
                } else {
                    exits -= signed;
                }
            }
            int finalStock = initial + entries - exits - sold;
            if (initial != 0 || entries != 0 || exits != 0 || sold != 0) {
                rows.add(new QuitoReportDTO.Row(
                        ProductCodes.fullCode(product.getSupplier().getCode(), product.getCategory().getCode(), product.getCode()),
                        product.getQuitoCode(), product.getName(), product.getVariant(), initial, entries, exits, sold,
                        soldValue, finalStock, product.getCurrentSalePrice()));
            }
        });
        rows.sort(Comparator.comparing(QuitoReportDTO.Row::fullCode));
        return new QuitoReportDTO(month.toString(), rows, rows.stream().mapToInt(QuitoReportDTO.Row::sold).sum(),
                rows.stream().map(QuitoReportDTO.Row::soldValue).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    /** Sales, cancellations and returns are recognised by the note named in their reference. */
    private Integer saleNumberOf(InventoryMovement movement) {
        String reference = movement.getReference();
        boolean fromSales = switch (movement.getReason()) {
            case SALE, SALE_CANCELLATION, CUSTOMER_RETURN -> true;
            default -> false;
        };
        if (!fromSales || reference == null || !reference.contains(SALE_REFERENCE_MARK)) {
            return null;
        }
        String number = reference.substring(reference.indexOf(SALE_REFERENCE_MARK) + SALE_REFERENCE_MARK.length()).trim();
        return number.matches("\\d+") ? Integer.valueOf(number) : null;
    }

    private static String key(int saleNumber, Long productId) {
        return saleNumber + ":" + productId;
    }
}
