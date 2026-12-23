package org.fundacionsiervos.management.sale.service;

import org.fundacionsiervos.management.sale.SaleReference;
import org.fundacionsiervos.management.common.audit.CurrentUser;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.common.code.ProductCodes;
import org.fundacionsiervos.management.customer.service.CustomerService;
import org.fundacionsiervos.management.inventory.entity.MovementReason;
import org.fundacionsiervos.management.inventory.service.PeriodGuard;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.sale.dto.PaymentRequestDTO;
import org.fundacionsiervos.management.sale.dto.RefundRequestDTO;
import org.fundacionsiervos.management.sale.dto.SaleRequestDTO;
import org.fundacionsiervos.management.sale.dto.SaleResponseDTO;
import org.fundacionsiervos.management.sale.entity.Sale;
import org.fundacionsiervos.management.sale.entity.SaleLine;
import org.fundacionsiervos.management.sale.entity.SaleStatus;
import org.fundacionsiervos.management.sale.entity.SaleType;
import org.fundacionsiervos.management.sale.exception.SaleNotFoundException;
import org.fundacionsiervos.management.sale.exception.SaleRuleException;
import org.fundacionsiervos.management.sale.repository.SaleRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Slf4j
@Service
public class SaleService {
    private final SaleRepository saleRepository;
    private final ProductRepository productRepository;
    private final CustomerService customerService;
    private final ProformaService proformaService;
    private final PaymentService paymentService;
    private final SaleStockService saleStock;
    private final PeriodGuard periodGuard;
    private final Clock clock;
    private final int firstNumber;

    public SaleService(SaleRepository saleRepository, ProductRepository productRepository,
                       CustomerService customerService, ProformaService proformaService, SaleStockService saleStock,
                       PaymentService paymentService,
                       PeriodGuard periodGuard,
                       Clock clock, @Value("${app.sales.first-number:1}") int firstNumber) {
        this.saleRepository = saleRepository;
        this.productRepository = productRepository;
        this.customerService = customerService;
        this.proformaService = proformaService;
        this.paymentService = paymentService;
        this.saleStock = saleStock;
        this.periodGuard = periodGuard;
        this.clock = clock;
        this.firstNumber = firstNumber;
    }

    @Transactional(readOnly = true)
    public List<SaleResponseDTO> findAll() {
        return saleRepository.findAllWithCustomer().stream().map(SaleResponseDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public SaleResponseDTO findById(Long id) {
        return SaleResponseDTO.from(get(id));
    }

    public Sale get(Long id) {
        return saleRepository.findById(id).orElseThrow(() -> new SaleNotFoundException(id));
    }

    @Transactional
    public SaleResponseDTO create(SaleRequestDTO request) {
        if (request.saleDate().isAfter(LocalDate.now(clock))) {
            throw new SaleRuleException("La fecha de la venta no puede ser futura");
        }
        periodGuard.assertOpen(request.saleDate());
        var productIds = request.lines().stream().map(SaleRequestDTO.Line::productId).filter(Objects::nonNull).toList();
        if (productIds.stream().distinct().count() != productIds.size()) {
            throw new SaleRuleException("Un artículo no puede repetirse en más de una línea");
        }

        Sale sale = new Sale();
        sale.setNumber(nextNumber());
        sale.setSaleDate(request.saleDate());
        sale.setCustomer(customerService.get(request.customerId()));
        sale.setStatus(SaleStatus.ACTIVE);
        sale.setType(request.type() == null ? SaleType.CASH : request.type());
        if (sale.getType() != SaleType.CASH) {
            if (request.dueDate() == null || request.dueDate().isBefore(request.saleDate())) {
                throw new SaleRuleException("Indique la fecha límite de pago, igual o posterior a la venta");
            }
            sale.setDueDate(request.dueDate());
        }
        sale.setNotes(request.notes() == null || request.notes().isBlank() ? null : request.notes().trim());
        sale.setCreatedAt(LocalDateTime.now(clock));

        for (SaleRequestDTO.Line line : request.lines()) {
            if (line.productId() == null) {
                sale.addLine(freeLine(line));
                continue;
            }
            Product product = productRepository.findByIdWithDetails(line.productId())
                    .orElseThrow(() -> new ProductNotFoundException(line.productId()));
            saleStock.assertAvailable(product, line.quantity());
            SaleLine saleLine = newLine(product, line.quantity());
            if (sale.getType() != SaleType.PLAN) {
                saleLine.setUnitCost(saleStock.deliver(product, line.quantity(), request.saleDate(), SaleReference.of(sale.getNumber())));
            }
            sale.addLine(saleLine);
        }
        if (sale.getType() != SaleType.PLAN) {
            sale.setDeliveredAt(request.saleDate());
        }
        applyTotals(sale, request);

        Sale saved = saleRepository.save(sale);
        if (request.payments() != null) {
            request.payments().forEach(payment -> paymentService.register(saved, payment, saved.getSaleDate()));
        }
        assertPaymentTerms(saved, request);
        deliverIfPaid(saved);
        if (request.proformaId() != null) {
            proformaService.markConverted(request.proformaId(), saved.getId());
        }
        log.info("Sale registered: number={}, customerId={}, total={}", saved.getNumber(), request.customerId(),
                saved.getTotal());
        return SaleResponseDTO.from(saved);
    }

    /** The units go back to the stock and the number is never used again. */
    @Transactional
    public SaleResponseDTO cancel(Long id, RefundRequestDTO refund) {
        Sale sale = get(id);
        if (sale.getStatus() == SaleStatus.CANCELLED) {
            throw new SaleRuleException("La nota de venta ya está anulada");
        }
        if (!sale.getReturns().isEmpty()) {
            throw new SaleRuleException("La venta tiene devoluciones y no se puede anular");
        }
        LocalDate today = LocalDate.now(clock);
        periodGuard.assertOpen(today);
        BigDecimal toGiveBack = sale.getPaid().subtract(sale.getRefunded());
        if (toGiveBack.signum() > 0) {
            var method = refund == null ? null : refund.refundMethod();
            sale.setCancelRefundAccount(paymentService.refundAccount(method, refund == null ? null : refund.bankAccountId()));
            sale.setCancelRefundMethod(method);
            sale.setCancelRefund(toGiveBack);
        }
        // A plan that was never delivered only frees its reservation.
        for (SaleLine line : sale.getDeliveredAt() == null ? List.<SaleLine>of() : articleLines(sale)) {
            Product product = productRepository.findById(line.getProductId())
                    .orElseThrow(() -> new ProductNotFoundException(line.getProductId()));
            saleStock.takeBack(product, line.getQuantity(), today, MovementReason.SALE_CANCELLATION,
                    line.getUnitCost(), "Anulación " + SaleReference.of(sale.getNumber()), null);
        }
        sale.setStatus(SaleStatus.CANCELLED);
        sale.setCancelledAt(LocalDateTime.now(clock));
        sale.setCancelledBy(CurrentUser.username().orElse(null));
        log.info("Sale cancelled: number={}", sale.getNumber());
        return SaleResponseDTO.from(sale);
    }

    /** A cash sale is paid in full when it is made. */
    private void assertPaymentTerms(Sale sale, SaleRequestDTO request) {
        if (sale.getType() == SaleType.CASH && sale.getBalance().signum() != 0) {
            throw new SaleRuleException("Falta pagar $" + sale.getBalance() + " de la venta");
        }
    }

    @Transactional
    public SaleResponseDTO addPayment(Long id, PaymentRequestDTO request) {
        Sale sale = get(id);
        paymentService.register(sale, request, LocalDate.now(clock));
        deliverIfPaid(sale);
        return SaleResponseDTO.from(sale);
    }

    /** A payment plan hands over its goods as soon as nothing is owed. */
    private void deliverIfPaid(Sale sale) {
        if (sale.getDeliveredAt() != null || sale.getBalance().signum() != 0) {
            return;
        }
        LocalDate today = LocalDate.now(clock);
        periodGuard.assertOpen(today);
        // Marked first so that these units no longer count as reserved.
        sale.setDeliveredAt(today);
        for (SaleLine line : articleLines(sale)) {
            Product product = productRepository.findByIdWithDetails(line.getProductId())
                    .orElseThrow(() -> new ProductNotFoundException(line.getProductId()));
            line.setUnitCost(saleStock.deliver(product, line.getQuantity(), today, SaleReference.of(sale.getNumber())));
        }
        log.info("Payment plan delivered: number={}", sale.getNumber());
    }

    @Transactional(readOnly = true)
    public Map<Long, Long> reservedQuantities() {
        return saleRepository.findReserved().stream().collect(Collectors.toMap(
                SaleRepository.Reserved::getProductId, SaleRepository.Reserved::getQuantity));
    }

    private static List<SaleLine> articleLines(Sale sale) {
        return sale.getLines().stream().filter(line -> line.getProductId() != null).toList();
    }

    /** A service written by hand: it has its own price and moves no stock. */
    private SaleLine freeLine(SaleRequestDTO.Line request) {
        if (request.description() == null || request.description().isBlank() || request.unitPrice() == null) {
            throw new SaleRuleException("Una línea sin artículo necesita descripción y precio");
        }
        SaleLine line = new SaleLine();
        line.setFullCode("");
        line.setName(request.description().strip());
        line.setQuantity(request.quantity());
        line.setUnitPrice(request.unitPrice());
        line.setTotal(request.unitPrice().multiply(BigDecimal.valueOf(request.quantity())));
        return line;
    }

    private SaleLine newLine(Product product, int quantity) {
        SaleLine line = new SaleLine();
        line.setProductId(product.getId());
        line.setFullCode(ProductCodes.fullCode(product.getSupplier().getCode(), product.getCategory().getCode(),
                product.getCode()));
        line.setName(product.getName());
        line.setVariant(product.getVariant());
        line.setAcquisitionType(product.getAcquisitionType());
        line.setQuantity(quantity);
        line.setUnitPrice(product.getCurrentSalePrice());
        line.setTotal(product.getCurrentSalePrice().multiply(BigDecimal.valueOf(quantity)));
        return line;
    }

    private void applyTotals(Sale sale, SaleRequestDTO request) {
        BigDecimal subtotal = sale.getLines().stream().map(SaleLine::getTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        sale.setSubtotal(subtotal);
        sale.setTransport(orZero(request.transport()));
        sale.setOther(orZero(request.other()));
        sale.setDonation(orZero(request.donation()));
        sale.setTotal(subtotal.add(sale.getTransport()).add(sale.getOther()).add(sale.getDonation()));
    }

    private BigDecimal orZero(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private int nextNumber() {
        Integer max = saleRepository.findMaxNumber();
        return max == null ? firstNumber : Math.max(max + 1, firstNumber);
    }
}
