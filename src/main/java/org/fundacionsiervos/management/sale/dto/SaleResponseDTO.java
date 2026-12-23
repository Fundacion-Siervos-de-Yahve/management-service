package org.fundacionsiervos.management.sale.dto;

import org.fundacionsiervos.management.customer.dto.CustomerResponseDTO;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.sale.entity.Sale;
import org.fundacionsiervos.management.sale.entity.SaleLine;
import org.fundacionsiervos.management.sale.entity.SaleStatus;
import org.fundacionsiervos.management.sale.entity.SaleType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record SaleResponseDTO(
        Long id,
        int number,
        LocalDate saleDate,
        SaleStatus status,
        SaleType type,
        LocalDate dueDate,
        LocalDate deliveredAt,
        CustomerResponseDTO customer,
        List<Line> lines,
        BigDecimal subtotal,
        BigDecimal transport,
        BigDecimal other,
        BigDecimal donation,
        BigDecimal total,
        BigDecimal paid,
        BigDecimal balance,
        List<PaymentResponseDTO> payments,
        List<Return> returns,
        String notes,
        LocalDateTime cancelledAt,
        String createdBy,
        String cancelledBy,
        BigDecimal cancelRefund
) {
    public record Line(Long id, Long productId, String fullCode, String name, String variant,
                       AcquisitionType acquisitionType, int quantity, BigDecimal unitPrice, BigDecimal unitCost,
                       BigDecimal total, int returnedQuantity) {
        static Line from(SaleLine l) {
            return new Line(l.getId(), l.getProductId(), l.getFullCode(), l.getName(), l.getVariant(),
                    l.getAcquisitionType(), l.getQuantity(), l.getUnitPrice(), l.getUnitCost(), l.getTotal(),
                    l.getReturnedQuantity());
        }
    }

    public record Return(Long id, LocalDate date, BigDecimal returnedValue, BigDecimal refund, String notes, String createdBy) {}

    public static SaleResponseDTO from(Sale s) {
        return new SaleResponseDTO(s.getId(), s.getNumber(), s.getSaleDate(), s.getStatus(), s.getType(), s.getDueDate(), s.getDeliveredAt(),
                CustomerResponseDTO.from(s.getCustomer()), s.getLines().stream().map(Line::from).toList(),
                s.getSubtotal(), s.getTransport(), s.getOther(), s.getDonation(), s.getTotal(), s.getPaid(), s.getBalance(),
                s.getPayments().stream().map(PaymentResponseDTO::from).toList(),
                s.getReturns().stream().map(r -> new Return(r.getId(), r.getDate(), r.getReturnedValue(), r.getRefund(),
                        r.getNotes(), r.getCreatedBy())).toList(), s.getNotes(),
                s.getCancelledAt(), s.getCreatedBy(), s.getCancelledBy(), s.getCancelRefund());
    }
}
