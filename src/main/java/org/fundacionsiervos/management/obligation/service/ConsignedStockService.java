package org.fundacionsiervos.management.obligation.service;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.common.code.ProductCodes;
import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.inventory.valuation.PepsCalculator;
import org.fundacionsiervos.management.inventory.valuation.PepsResult;
import org.fundacionsiervos.management.obligation.dto.ConsignedStockDTO;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ConsignedStockService {
    private final InventoryMovementRepository movementRepository;
    private final PepsCalculator calculator;
    private final Clock clock;

    /** Oldest goods first, since they can stay unsold for years. */
    @Transactional(readOnly = true)
    public List<ConsignedStockDTO> findAll() {
        Map<Product, List<InventoryMovement>> byProduct = movementRepository
                .findForValuation(LocalDate.now(clock), null, AcquisitionType.GYE_CONSIGNACION).stream()
                .collect(Collectors.groupingBy(InventoryMovement::getProduct, LinkedHashMap::new, Collectors.toList()));
        List<ConsignedStockDTO> result = new ArrayList<>();
        byProduct.forEach((product, movements) -> {
            PepsResult peps = calculator.calculate(movements, product.getCurrentCostPrice());
            if (peps.remainingQuantity() <= 0) {
                return;
            }
            Long oldestLot = peps.remainingLots().getFirst().movementId();
            LocalDate since = movements.stream().filter(m -> m.getId().equals(oldestLot)).findFirst()
                    .map(InventoryMovement::getMovementDate).orElse(null);
            result.add(new ConsignedStockDTO(product.getId(), product.getSupplier().getCode(),
                    product.getSupplier().getName(),
                    ProductCodes.fullCode(product.getSupplier().getCode(), product.getCategory().getCode(), product.getCode()),
                    product.getName(), product.getVariant(), peps.remainingQuantity(), peps.remainingValue(), since));
        });
        result.sort(Comparator.comparing(ConsignedStockDTO::since, Comparator.nullsLast(Comparator.naturalOrder())));
        return result;
    }
}
