package org.fundacionsiervos.management.inventory.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.common.code.ProductCodes;
import org.fundacionsiervos.management.inventory.dto.ValuationResponseDTO;
import org.fundacionsiervos.management.inventory.dto.ValuationResponseDTO.ModalityTotal;
import org.fundacionsiervos.management.inventory.dto.ValuationResponseDTO.ProductValuation;
import org.fundacionsiervos.management.inventory.dto.ValuationResponseDTO.SupplierValuation;
import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.inventory.valuation.PepsCalculator;
import org.fundacionsiervos.management.inventory.valuation.PepsResult;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

import static org.fundacionsiervos.management.inventory.InventoryConstants.MONEY_SCALE;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryValuationService {
    private final InventoryMovementRepository movementRepository;
    private final PepsCalculator calculator;

    /** Lots of each modality are valued on their own, as the foundation keeps separate kardex per modality. */
    @Transactional(readOnly = true)
    public ValuationResponseDTO valuate(LocalDate asOf, Long supplierId, AcquisitionType acquisitionType) {
        log.debug("Valuating inventory as of {}: supplierId={}, acquisitionType={}", asOf, supplierId, acquisitionType);
        Map<ProductModality, List<InventoryMovement>> groups = new LinkedHashMap<>();
        for (InventoryMovement m : movementRepository.findForValuation(asOf, supplierId, acquisitionType)) {
            groups.computeIfAbsent(new ProductModality(m.getProduct(), m.getAcquisitionType()),
                    key -> new ArrayList<>()).add(m);
        }

        Map<Long, List<ProductValuation>> rowsBySupplier = new LinkedHashMap<>();
        Map<Long, Product> suppliersProduct = new LinkedHashMap<>();
        Map<AcquisitionType, long[]> modalityQuantity = new EnumMap<>(AcquisitionType.class);
        Map<AcquisitionType, BigDecimal> modalityValue = new EnumMap<>(AcquisitionType.class);

        groups.forEach((key, movements) -> {
            PepsResult result = calculator.calculate(movements, key.product().getCurrentCostPrice());
            Product p = key.product();
            BigDecimal value = result.remainingValue().setScale(MONEY_SCALE, RoundingMode.HALF_UP);
            rowsBySupplier.computeIfAbsent(p.getSupplier().getId(), id -> new ArrayList<>())
                    .add(new ProductValuation(p.getId(), p.getCode(),
                            ProductCodes.fullCode(p.getSupplier().getCode(), p.getCategory().getCode(), p.getCode()),
                            p.getCategory().getCode(), p.getName(), p.getVariant(),
                            key.modality(), result.remainingQuantity(), value));
            suppliersProduct.putIfAbsent(p.getSupplier().getId(), p);
            modalityQuantity.computeIfAbsent(key.modality(), k -> new long[1])[0] += result.remainingQuantity();
            modalityValue.merge(key.modality(), value, BigDecimal::add);
        });

        List<SupplierValuation> suppliers = rowsBySupplier.entrySet().stream().map(e -> {
            var supplier = suppliersProduct.get(e.getKey()).getSupplier();
            long quantity = e.getValue().stream().mapToLong(ProductValuation::quantity).sum();
            BigDecimal value = e.getValue().stream().map(ProductValuation::value)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            return new SupplierValuation(supplier.getId(), supplier.getCode(), supplier.getName(),
                    quantity, value, e.getValue());
        }).sorted(Comparator.comparing(SupplierValuation::supplierCode)).toList();

        Map<AcquisitionType, ModalityTotal> byModality = new EnumMap<>(AcquisitionType.class);
        modalityQuantity.forEach((type, q) -> byModality.put(type, new ModalityTotal(q[0], modalityValue.get(type))));

        return new ValuationResponseDTO(asOf,
                suppliers.stream().mapToLong(SupplierValuation::totalQuantity).sum(),
                suppliers.stream().map(SupplierValuation::totalValue).reduce(BigDecimal.ZERO, BigDecimal::add),
                byModality, suppliers);
    }

    private record ProductModality(Product product, AcquisitionType modality) {}
}
