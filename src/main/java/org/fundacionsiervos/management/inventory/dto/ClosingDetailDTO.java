package org.fundacionsiervos.management.inventory.dto;

import org.fundacionsiervos.management.inventory.entity.InventoryClosing;
import org.fundacionsiervos.management.inventory.entity.InventoryClosingLine;
import org.fundacionsiervos.management.product.entity.AcquisitionType;

import java.math.BigDecimal;
import java.util.List;

public record ClosingDetailDTO(ClosingSummaryDTO closing, List<Line> lines) {
    public record Line(Long productId, String supplierCode, String supplierName, String fullCode, String name,
                       String variant, AcquisitionType acquisitionType, long quantity, BigDecimal value) {
        static Line from(InventoryClosingLine l) {
            return new Line(l.getProductId(), l.getSupplierCode(), l.getSupplierName(), l.getFullCode(), l.getName(),
                    l.getVariant(), l.getAcquisitionType(), l.getQuantity(), l.getValue());
        }
    }

    public static ClosingDetailDTO from(InventoryClosing c) {
        return new ClosingDetailDTO(ClosingSummaryDTO.from(c), c.getLines().stream().map(Line::from).toList());
    }
}
