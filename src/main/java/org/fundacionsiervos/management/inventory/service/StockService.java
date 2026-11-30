package org.fundacionsiervos.management.inventory.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.EnumMap;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockService {
    private final InventoryMovementRepository movements;

    /** Stock = entries - exits. asOf (inclusive) null means "all movements". */
    @Transactional(readOnly = true)
    public int getStock(Long productId, LocalDate asOf) {
        Long total = movements.sumStock(productId, asOf);
        return total == null ? 0 : Math.toIntExact(total);
    }

    @Transactional(readOnly = true)
    public Map<AcquisitionType, Integer> getStockByAcquisitionType(Long productId, LocalDate asOf) {
        Map<AcquisitionType, Integer> result = new EnumMap<>(AcquisitionType.class);
        for (var row : movements.sumStockByAcquisitionType(productId, asOf)) {
            result.put(row.getType(), row.getTotal() == null ? 0 : Math.toIntExact(row.getTotal()));
        }
        return result;
    }
}
