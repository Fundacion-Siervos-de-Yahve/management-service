package org.fundacionsiervos.management.sale.dto;

import org.fundacionsiervos.management.customer.dto.CustomerResponseDTO;
import org.fundacionsiervos.management.sale.entity.Proforma;
import org.fundacionsiervos.management.sale.entity.ProformaLine;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** {@code code} looks like {@code 015-2026}. */
public record ProformaResponseDTO(
        Long id,
        String code,
        LocalDate date,
        CustomerResponseDTO customer,
        List<Line> lines,
        BigDecimal transport,
        BigDecimal other,
        BigDecimal total,
        String notes,
        Long saleId,
        String createdBy,
        String updatedBy
) {
    public record Line(Long productId, String fullCode, String name, String variant, int quantity,
                       BigDecimal unitPrice, BigDecimal total) {
        static Line from(ProformaLine l) {
            return new Line(l.getProductId(), l.getFullCode(), l.getName(), l.getVariant(), l.getQuantity(),
                    l.getUnitPrice(), l.getTotal());
        }
    }

    public static ProformaResponseDTO from(Proforma p) {
        return new ProformaResponseDTO(p.getId(), "%03d-%d".formatted(p.getNumber(), p.getYear()), p.getDate(),
                CustomerResponseDTO.from(p.getCustomer()), p.getLines().stream().map(Line::from).toList(),
                p.getTransport(), p.getOther(), p.getTotal(), p.getNotes(), p.getSaleId(), p.getCreatedBy(), p.getUpdatedBy());
    }
}
