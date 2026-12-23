package org.fundacionsiervos.management.product.service;

import java.time.Clock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.product.dto.PriceHistoryResponseDTO;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.product.entity.ProductPriceHistory;
import org.fundacionsiervos.management.product.repository.ProductPriceHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductPriceHistoryService {
    private final Clock clock;

    private final ProductPriceHistoryRepository productPriceHistoryRepository;
    private final ProductRepository productRepository;

    /** Price changes of a product, newest first. A product without records returns an empty list. */
    @Transactional(readOnly = true)
    public List<PriceHistoryResponseDTO> getHistory(Long productId) {
        if (!productRepository.existsById(productId)) {
            throw new ProductNotFoundException(productId);
        }
        List<PriceHistoryResponseDTO> history = productPriceHistoryRepository
                .findAllByProductIdOrderByUpdatedAtDescIdDesc(productId).stream()
                .map(PriceHistoryResponseDTO::from)
                .toList();
        log.debug("Price history of productId={}: {} record(s)", productId, history.size());
        return history;
    }

    @Transactional
    public void logInitialPrice(Product product) {
        log.info("Recording initial price in history for productId={}, salePrice={}, costPrice={}",
                product.getId(), product.getCurrentSalePrice(), product.getCurrentCostPrice());

        ProductPriceHistory initialHistory = ProductPriceHistory.builder()
                .product(product)
                .previousPrice(product.getCurrentSalePrice())
                .newPrice(product.getCurrentSalePrice())
                .previousCost(product.getCurrentCostPrice())
                .newCost(product.getCurrentCostPrice())
                .utility(product.getUtility())
                .updatedAt(LocalDateTime.now(clock))
                .batchId(null)
                .build();

        productPriceHistoryRepository.save(initialHistory);
    }

    @Transactional
    public void logPriceUpdate(Product product, BigDecimal oldSalePrice, BigDecimal oldCostPrice, UUID batchId) {
        log.info("Recording price update in history: productId={}, price: {} -> {}, cost: {} -> {}, batchId={}",
                product.getId(), oldSalePrice, product.getCurrentSalePrice(),
                oldCostPrice, product.getCurrentCostPrice(), batchId);

        ProductPriceHistory updateHistory = ProductPriceHistory.builder()
                .product(product)
                .previousPrice(oldSalePrice)
                .newPrice(product.getCurrentSalePrice())
                .previousCost(oldCostPrice)
                .newCost(product.getCurrentCostPrice())
                .utility(product.getUtility())
                .updatedAt(LocalDateTime.now(clock))
                .batchId(batchId)
                .build();

        productPriceHistoryRepository.save(updateHistory);
    }
}

