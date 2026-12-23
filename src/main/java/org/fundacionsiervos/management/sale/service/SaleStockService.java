package org.fundacionsiervos.management.sale.service;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.inventory.entity.MovementReason;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.inventory.service.Balances;
import org.fundacionsiervos.management.inventory.service.StockService;
import org.fundacionsiervos.management.inventory.valuation.PepsCalculator;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.sale.exception.SaleRuleException;
import org.fundacionsiervos.management.sale.repository.SaleRepository;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.List;

import static org.fundacionsiervos.management.inventory.InventoryConstants.MONEY_SCALE;

/** The inventory side of a sale. Callers run it inside their own transaction. */
@Component
@RequiredArgsConstructor
public class SaleStockService {
    private final InventoryMovementRepository movementRepository;
    private final StockService stockService;
    private final PepsCalculator pepsCalculator;
    private final SaleRepository saleRepository;

    /** Free units: stock minus what payment plans have reserved. */
    public void assertAvailable(Product product, int quantity) {
        long available = stockService.getStock(product.getId(), null) - saleRepository.reservedQuantity(product.getId());
        if (quantity > available) {
            throw new SaleRuleException("Solo hay " + available + " unidades de " + describe(product));
        }
    }

    /** Takes the units out of the stock and returns their PEPS unit cost. */
    public BigDecimal deliver(Product product, int quantity, LocalDate date, String reference) {
        InventoryMovement exit = movementRepository.save(InventoryMovement.builder()
                .product(product)
                .direction(MovementDirection.OUT)
                .reason(MovementReason.SALE)
                .quantity(quantity)
                .movementDate(date)
                .reference(reference)
                .build());
        List<InventoryMovement> movements =
                movementRepository.findAllByProductIdOrderByMovementDateAscIdAsc(product.getId());
        Balances.assertNeverNegative(movements, date);
        return pepsCalculator.calculate(movements, product.getCurrentCostPrice()).movements().stream()
                .filter(cost -> cost.movementId().equals(exit.getId()))
                .findFirst()
                .map(cost -> cost.totalCost().divide(BigDecimal.valueOf(quantity), MONEY_SCALE, RoundingMode.HALF_UP))
                .orElse(product.getCurrentCostPrice());
    }

    /** Puts units back (cancellation or customer return). */
    public InventoryMovement takeBack(Product product, int quantity, LocalDate date, MovementReason reason,
                                      BigDecimal unitCost, String reference, String documentCode) {
        return movementRepository.save(InventoryMovement.builder()
                .product(product)
                .direction(MovementDirection.IN)
                .reason(reason)
                .quantity(quantity)
                .movementDate(date)
                .unitCost(unitCost)
                .reference(reference)
                .documentCode(documentCode)
                .build());
    }

    private String describe(Product product) {
        return product.getName() + (product.getVariant() == null ? "" : " (" + product.getVariant() + ")");
    }
}
