package org.fundacionsiervos.management.inventory.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.inventory.valuation.PepsCalculator;
import org.fundacionsiervos.management.inventory.valuation.PepsResult;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Slf4j
@Service
@RequiredArgsConstructor
public class PepsValuationService {
    private final ProductRepository productRepository;
    private final InventoryMovementRepository movementRepository;
    private final PepsCalculator calculator;

    /** PEPS valuation of a product up to and including {@code asOf} (null = all movements). */
    @Transactional(readOnly = true)
    public PepsResult valuate(Long productId, LocalDate asOf) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));
        log.debug("Valuating product {} as of {}", productId, asOf);
        var movements = movementRepository.findAllByProductIdOrderByMovementDateAscIdAsc(productId).stream()
                .filter(m -> asOf == null || !m.getMovementDate().isAfter(asOf))
                .toList();
        return calculator.calculate(movements, product.getCurrentCostPrice());
    }
}
