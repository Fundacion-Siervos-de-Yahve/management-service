package org.fundacionsiervos.management.inventory.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.common.code.ProductCodes;
import org.fundacionsiervos.management.inventory.dto.KardexEntryDTO;
import org.fundacionsiervos.management.inventory.dto.KardexEntryDTO.LotConsumptionDTO;
import org.fundacionsiervos.management.inventory.dto.KardexResponseDTO;
import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.inventory.valuation.PepsCalculator;
import org.fundacionsiervos.management.inventory.valuation.PepsResult.MovementCost;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;

import static org.fundacionsiervos.management.inventory.InventoryConstants.INITIAL_BALANCE;
import static org.fundacionsiervos.management.inventory.InventoryConstants.MONEY_SCALE;

@Slf4j
@Service
@RequiredArgsConstructor
public class KardexService {
    private final ProductRepository productRepository;
    private final InventoryMovementRepository movementRepository;
    private final PepsCalculator calculator;

    /** Read-only history ordered by date then id, with PEPS costs and the running balance after each movement. */
    @Transactional(readOnly = true)
    public KardexResponseDTO getKardex(Long productId) {
        Product product = productRepository.findByIdWithDetails(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
        log.debug("Building kardex: productId={}", productId);
        List<InventoryMovement> movements = movementRepository.findAllByProductIdOrderByMovementDateAscIdAsc(productId);
        Map<Long, MovementCost> costs = costByMovement(movements, product.getCurrentCostPrice());

        List<KardexEntryDTO> entries = new ArrayList<>();
        int balance = INITIAL_BALANCE;
        BigDecimal balanceValue = BigDecimal.ZERO;
        for (InventoryMovement m : movements) {
            MovementCost cost = costs.get(m.getId());
            boolean isEntry = m.getDirection() == MovementDirection.IN;
            balance += isEntry ? m.getQuantity() : -m.getQuantity();
            balanceValue = isEntry ? balanceValue.add(cost.totalCost()) : balanceValue.subtract(cost.totalCost());
            entries.add(new KardexEntryDTO(m.getId(), m.getDocumentCode(), m.getMovementDate(), m.getDirection(), m.getReason(),
                    m.getQuantity(), m.getReference(), m.getUnitCost(), perUnit(cost),
                    money(cost.totalCost()), cost.consumptions().stream()
                    .map(c -> new LotConsumptionDTO(c.lotMovementId(), c.quantity(), money(c.unitCost()), money(c.value())))
                    .toList(),
                    m.getAcquisitionType(),
                    m.getRelatedMovement() == null ? null : m.getRelatedMovement().getId(),
                    balance, money(balanceValue), m.getCreatedBy()));
        }
        return new KardexResponseDTO(product.getId(), product.getCode(),
                ProductCodes.fullCode(product.getSupplier().getCode(), product.getCategory().getCode(), product.getCode()),
                product.getName(),
                product.getVariant(), entries, balance, money(balanceValue));
    }

    /** Lots of each modality are consumed on their own, so each modality is calculated separately. */
    private Map<Long, MovementCost> costByMovement(List<InventoryMovement> movements, BigDecimal fallbackCost) {
        Map<AcquisitionType, List<InventoryMovement>> byModality = new EnumMap<>(AcquisitionType.class);
        movements.forEach(m -> byModality.computeIfAbsent(m.getAcquisitionType(), k -> new ArrayList<>()).add(m));

        Map<Long, MovementCost> costs = new HashMap<>();
        byModality.values().forEach(group -> calculator.calculate(group, fallbackCost).movements()
                .forEach(c -> costs.put(c.movementId(), c)));
        return costs;
    }

    private BigDecimal perUnit(MovementCost cost) {
        return cost.totalCost().divide(BigDecimal.valueOf(cost.quantity()), MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal money(BigDecimal value) {
        return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }
}
