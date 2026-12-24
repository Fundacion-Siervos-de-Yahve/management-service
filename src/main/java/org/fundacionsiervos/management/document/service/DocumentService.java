package org.fundacionsiervos.management.document.service;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.category.entity.Category;
import org.fundacionsiervos.management.category.repository.CategoryRepository;
import org.fundacionsiervos.management.common.audit.CurrentUser;
import org.fundacionsiervos.management.inventory.service.InventoryValuationService;
import org.fundacionsiervos.management.inventory.service.KardexService;
import org.fundacionsiervos.management.inventory.service.StockAsOfService;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.report.service.QuitoReportService;
import org.fundacionsiervos.management.sale.repository.SaleLineRepository;
import org.fundacionsiervos.management.document.engine.PdfWriter;
import org.fundacionsiervos.management.document.engine.Sheet;
import org.fundacionsiervos.management.document.engine.XlsxWriter;
import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.sale.entity.BankAccount;
import org.fundacionsiervos.management.sale.exception.ProformaNotFoundException;
import org.fundacionsiervos.management.sale.exception.SaleNotFoundException;
import org.fundacionsiervos.management.sale.repository.BankAccountRepository;
import org.fundacionsiervos.management.sale.repository.ProformaRepository;
import org.fundacionsiervos.management.sale.repository.SaleRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.fundacionsiervos.management.common.GlobalConstants.SUPPLIER_CODE_PREFIX;
import static org.fundacionsiervos.management.inventory.InventoryConstants.MONEY_SCALE;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class DocumentService {
    private final SaleRepository saleRepository;
    private final ProformaRepository proformaRepository;
    private final BankAccountRepository bankAccountRepository;
    private final InventoryMovementRepository movementRepository;
    private final SaleLineRepository saleLineRepository;
    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final QuitoReportService quitoReportService;
    private final StockAsOfService stockAsOfService;
    private final InventoryValuationService valuationService;
    private final KardexService kardexService;
    private final XlsxWriter xlsxWriter;
    private final PdfWriter pdfWriter;

    public DocumentFile saleNote(Long id, DocumentFormat format) {
        var sale = saleRepository.findById(id).orElseThrow(() -> new SaleNotFoundException(id));
        return file("Nota de venta " + sale.getNumber(), format, List.of(SaleNoteDocument.build(sale, accounts())));
    }

    public DocumentFile proforma(Long id, DocumentFormat format) {
        var proforma = proformaRepository.findById(id).orElseThrow(() -> new ProformaNotFoundException(id));
        Sheet sheet = ProformaDocument.build(proforma, accounts());
        return file(sheet.name(), format, List.of(sheet));
    }

    public DocumentFile movement(String documentCode, DocumentFormat format) {
        List<InventoryMovement> movements = movementRepository.findByDocumentCodeOrderById(documentCode);
        if (movements.isEmpty()) {
            throw new DocumentNotFoundException(documentCode);
        }
        return file(documentCode, format, List.of(MovementDocument.build(movements)));
    }

    public DocumentFile salesReport(LocalDate from, LocalDate to, Long customerId, DocumentFormat format) {
        var lines = saleLineRepository.findDelivered(from, to).stream()
                .filter(line -> customerId == null || line.getSale().getCustomer().getId().equals(customerId))
                .toList();
        String author = CurrentUser.username().orElse("");
        return file("Ventas del " + from + " al " + to, format, SalesReportDocument.build(lines, accounts(), author));
    }

    public DocumentFile quitoReport(YearMonth month, DocumentFormat format) {
        return file("Reporte de Quito " + month, format,
                List.of(QuitoReportDocument.build(month, quitoReportService.report(month))));
    }

    /** One sheet for the given modality, or one for each when none is given. */
    public DocumentFile inventory(LocalDate date, Long supplierId, AcquisitionType type, DocumentFormat format) {
        List<AcquisitionType> types = type == null ? List.of(AcquisitionType.values()) : List.of(type);
        List<Sheet> sheets = types.stream()
                .map(each -> InventoryAnnexDocument.build(each, date, inventoryLines(date, supplierId, each)))
                .toList();
        return file("Inventario al " + date, format, sheets);
    }

    public DocumentFile kardex(Long productId, DocumentFormat format) {
        var kardex = kardexService.getKardex(productId);
        return file("Kardex PR" + kardex.fullCode(), format, List.of(KardexDocument.build(kardex)));
    }

    /** Every article of the modality, also those with no units left. */
    private List<InventoryAnnexDocument.Line> inventoryLines(LocalDate date, Long supplierId, AcquisitionType type) {
        Map<Long, BigDecimal> values = valuationService.valuate(date, supplierId, type).suppliers().stream()
                .flatMap(s -> s.products().stream())
                .collect(Collectors.toMap(p -> p.productId(), p -> p.value(), BigDecimal::add));
        Map<String, String> categories = categoryRepository.findAll().stream()
                .collect(Collectors.toMap(Category::getCode, Category::getName));
        Map<Long, BigDecimal> costs = productRepository.findAll().stream()
                .collect(Collectors.toMap(Product::getId, Product::getCurrentCostPrice));
        return stockAsOfService.getStockAsOf(date, supplierId, type).suppliers().stream()
                .flatMap(supplier -> supplier.products().stream().map(p -> {
                    BigDecimal value = values.getOrDefault(p.productId(), BigDecimal.ZERO);
                    BigDecimal unit = p.quantity() > 0
                            ? value.divide(BigDecimal.valueOf(p.quantity()), MONEY_SCALE, RoundingMode.HALF_UP)
                            : costs.get(p.productId());
                    String name = p.variant() == null ? p.name() : p.name() + " (" + p.variant() + ")";
                    return new InventoryAnnexDocument.Line(supplier.supplierCode() + " " + supplier.supplierName(),
                            supplier.supplierCode() + p.categoryCode() + " " + categories.get(p.categoryCode()),
                            SUPPLIER_CODE_PREFIX + p.fullCode(), name, p.quantity(), unit, value);
                }))
                .toList();
    }

    private List<BankAccount> accounts() {
        return bankAccountRepository.findAll(Sort.by("id"));
    }

    private DocumentFile file(String name, DocumentFormat format, List<Sheet> sheets) {
        byte[] content = format == DocumentFormat.PDF ? pdfWriter.write(sheets) : xlsxWriter.write(sheets);
        return new DocumentFile(name + "." + format.extension(), format.contentType(), content);
    }
}
