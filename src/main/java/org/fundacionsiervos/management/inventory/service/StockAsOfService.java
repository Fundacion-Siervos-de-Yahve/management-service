package org.fundacionsiervos.management.inventory.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.common.code.ProductCodes;
import org.fundacionsiervos.management.inventory.dto.StockAsOfResponseDTO;
import org.fundacionsiervos.management.inventory.dto.StockAsOfResponseDTO.ProductStock;
import org.fundacionsiervos.management.inventory.dto.StockAsOfResponseDTO.SupplierStock;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository.StockAsOfRow;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockAsOfService {
    private final InventoryMovementRepository movementRepository;

    /** Future dates are allowed: they simply return the current stock. */
    @Transactional(readOnly = true)
    public StockAsOfResponseDTO getStockAsOf(LocalDate asOf, Long supplierId, AcquisitionType acquisitionType) {
        log.debug("Querying stock as of {}: supplierId={}, acquisitionType={}", asOf, supplierId, acquisitionType);
        Map<Long, List<StockAsOfRow>> rowsBySupplier = new LinkedHashMap<>();
        for (StockAsOfRow row : movementRepository.findStockAsOf(asOf, supplierId, acquisitionType)) {
            rowsBySupplier.computeIfAbsent(row.getSupplierId(), id -> new ArrayList<>()).add(row);
        }

        List<SupplierStock> suppliers = rowsBySupplier.values().stream().map(rows -> {
            List<ProductStock> products = rows.stream()
                    .map(r -> new ProductStock(r.getProductId(), r.getCode(),
                            ProductCodes.fullCode(r.getSupplierCode(), r.getCategoryCode(), r.getCode()), r.getCategoryCode(), r.getName(), r.getVariant(),
                            r.getAcquisitionType(), r.getQuantity()))
                    .toList();
            StockAsOfRow first = rows.getFirst();
            long total = products.stream().mapToLong(ProductStock::quantity).sum();
            return new SupplierStock(first.getSupplierId(), first.getSupplierCode(), first.getSupplierName(),
                    total, products);
        }).toList();

        return new StockAsOfResponseDTO(asOf, suppliers);
    }
}
