package org.fundacionsiervos.management.product.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.entity.ProductPriceHistory;
import org.fundacionsiervos.management.product.repository.ProductPriceHistoryRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductPriceHistoryService {

    private final ProductPriceHistoryRepository productPriceHistoryRepository;

    @Transactional
    public void logInitialPrice(Product product) {
        log.info("Recording initial price in history for productId={}, sku='{}', salePrice={}, costPrice={}",
                product.getId(), product.getSku(), product.getCurrentSalePrice(), product.getCurrentCostPrice());

        ProductPriceHistory initialHistory = ProductPriceHistory.builder()
                .product(product)
                .previousPrice(product.getCurrentSalePrice())
                .newPrice(product.getCurrentSalePrice())
                .previousCost(product.getCurrentCostPrice())
                .newCost(product.getCurrentCostPrice())
                .utility(product.getUtility())
                .updatedAt(LocalDateTime.now())
                .batchId(null)
                .build();

        productPriceHistoryRepository.save(initialHistory);
    }

    @Transactional
    public void logPriceUpdate(Product product, BigDecimal oldSalePrice, BigDecimal oldCostPrice, Long batchId) {
        log.info("Recording price update in history: productId={}, sku='{}', price: {} -> {}, cost: {} -> {}, batchId={}",
                product.getId(), product.getSku(), oldSalePrice, product.getCurrentSalePrice(),
                oldCostPrice, product.getCurrentCostPrice(), batchId);

        ProductPriceHistory updateHistory = ProductPriceHistory.builder()
                .product(product)
                .previousPrice(oldSalePrice)
                .newPrice(product.getCurrentSalePrice())
                .previousCost(oldCostPrice)
                .newCost(product.getCurrentCostPrice())
                .utility(product.getUtility())
                .updatedAt(LocalDateTime.now())
                .batchId(batchId)
                .build();

        productPriceHistoryRepository.save(updateHistory);
    }
}

