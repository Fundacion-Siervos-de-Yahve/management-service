package org.fundacionsiervos.management.inventory.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.category.component.CategoryCodeFormatter;
import org.fundacionsiervos.management.common.code.ProductCodes;
import org.fundacionsiervos.management.inventory.dto.ProductStockResponseDTO;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class StockQueryService {
    private final ProductRepository productRepository;
    private final StockService stockService;
    private final CategoryCodeFormatter codeFormatter;

    @Transactional(readOnly = true)
    public ProductStockResponseDTO getByProductId(Long id) {
        log.debug("Querying stock of productId={}", id);
        Product product = productRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        return toDto(product);
    }

    /** Stock of every variant of a product group (supplier + category + code). */
    @Transactional(readOnly = true)
    public List<ProductStockResponseDTO> getByGroup(Long supplierId, Long categoryId, String code) {
        String formatted = codeFormatter.format(codeFormatter.parseNumber(code));
        List<Product> group = productRepository.findAllBySupplierIdAndCategoryIdAndCode(supplierId, categoryId, formatted);
        if (group.isEmpty()) {
            throw new ProductNotFoundException(formatted, supplierId);
        }
        return group.stream().map(this::toDto).toList();
    }

    private ProductStockResponseDTO toDto(Product p) {
        Map<?, Integer> breakdown = stockService.getStockByAcquisitionType(p.getId(), null);
        int quantity = stockService.getStock(p.getId(), null);
        @SuppressWarnings("unchecked")
        var byType = (Map<org.fundacionsiervos.management.product.entity.AcquisitionType, Integer>) breakdown;
        return new ProductStockResponseDTO(p.getId(), p.getCode(),
                ProductCodes.fullCode(p.getSupplier().getCode(), p.getCategory().getCode(), p.getCode()),
                p.getCategory().getId(), p.getCategory().getCode(), p.getName(), p.getVariant(),
                p.getSupplier().getId(), p.getSupplier().getCode(), p.getAcquisitionType(),
                quantity, byType, !byType.isEmpty());
    }
}
