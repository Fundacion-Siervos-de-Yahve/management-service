package org.fundacionsiervos.management.product.dto;

import org.fundacionsiervos.management.product.entity.ProductPriceHistory;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/** One price change of a product. {@code initial} is true for the record created with the product. */
public record PriceHistoryResponseDTO(
        Long id,
        LocalDateTime updatedAt,
        BigDecimal previousCost,
        BigDecimal newCost,
        BigDecimal previousPrice,
        BigDecimal newPrice,
        BigDecimal utility,
        UUID batchId,
        boolean initial,
        String createdBy
) {
    public static PriceHistoryResponseDTO from(ProductPriceHistory h) {
        return new PriceHistoryResponseDTO(h.getId(), h.getUpdatedAt(), h.getPreviousCost(), h.getNewCost(),
                h.getPreviousPrice(), h.getNewPrice(), h.getUtility(), h.getBatchId(), h.getBatchId() == null, h.getCreatedBy());
    }
}
