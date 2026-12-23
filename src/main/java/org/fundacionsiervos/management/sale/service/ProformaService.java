package org.fundacionsiervos.management.sale.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.common.code.ProductCodes;
import org.fundacionsiervos.management.customer.service.CustomerService;
import org.fundacionsiervos.management.inventory.service.DocumentNumberService;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.sale.dto.ProformaRequestDTO;
import org.fundacionsiervos.management.sale.dto.ProformaResponseDTO;
import org.fundacionsiervos.management.sale.dto.SaleRequestDTO;
import org.fundacionsiervos.management.sale.entity.Proforma;
import org.fundacionsiervos.management.sale.entity.ProformaLine;
import org.fundacionsiervos.management.sale.exception.ProformaNotFoundException;
import org.fundacionsiervos.management.sale.exception.SaleRuleException;
import org.fundacionsiervos.management.sale.repository.ProformaRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProformaService {
    private final ProformaRepository proformaRepository;
    private final ProductRepository productRepository;
    private final CustomerService customerService;
    private final DocumentNumberService documentNumbers;

    @Transactional(readOnly = true)
    public List<ProformaResponseDTO> findAll() {
        return proformaRepository.findAllWithCustomer().stream().map(ProformaResponseDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public ProformaResponseDTO findById(Long id) {
        return ProformaResponseDTO.from(get(id));
    }

    @Transactional
    public ProformaResponseDTO create(ProformaRequestDTO request) {
        Proforma proforma = new Proforma();
        proforma.setYear(request.date().getYear());
        proforma.setNumber(documentNumbers.nextNumber(DocumentNumberService.PROFORMA_PREFIX, request.date()));
        apply(proforma, request);
        Proforma saved = proformaRepository.save(proforma);
        log.info("Proforma created: id={}, number={}", saved.getId(), saved.getNumber());
        return ProformaResponseDTO.from(saved);
    }

    @Transactional
    public ProformaResponseDTO update(Long id, ProformaRequestDTO request) {
        Proforma proforma = getOpen(id);
        apply(proforma, request);
        log.info("Proforma updated: id={}", id);
        return ProformaResponseDTO.from(proforma);
    }

    /** Called when a sale is made from the proforma, inside the sale transaction. */
    @Transactional
    public void markConverted(Long id, Long saleId) {
        getOpen(id).setSaleId(saleId);
    }

    private Proforma get(Long id) {
        return proformaRepository.findById(id).orElseThrow(() -> new ProformaNotFoundException(id));
    }

    private Proforma getOpen(Long id) {
        Proforma proforma = get(id);
        if (proforma.getSaleId() != null) {
            throw new SaleRuleException("La proforma ya se convirtió en venta");
        }
        return proforma;
    }

    private void apply(Proforma proforma, ProformaRequestDTO request) {
        proforma.setDate(request.date());
        proforma.setCustomer(customerService.get(request.customerId()));
        proforma.getLines().clear();
        for (SaleRequestDTO.Line line : request.lines()) {
            if (line.productId() == null) {
                throw new SaleRuleException("La proforma solo admite artículos");
            }
            Product product = productRepository.findByIdWithDetails(line.productId())
                    .orElseThrow(() -> new ProductNotFoundException(line.productId()));
            ProformaLine item = new ProformaLine();
            item.setProforma(proforma);
            item.setProductId(product.getId());
            item.setFullCode(ProductCodes.fullCode(product.getSupplier().getCode(), product.getCategory().getCode(),
                    product.getCode()));
            item.setName(product.getName());
            item.setVariant(product.getVariant());
            item.setQuantity(line.quantity());
            item.setUnitPrice(product.getCurrentSalePrice());
            item.setTotal(product.getCurrentSalePrice().multiply(BigDecimal.valueOf(line.quantity())));
            proforma.getLines().add(item);
        }
        proforma.setTransport(request.transport() == null ? BigDecimal.ZERO : request.transport());
        proforma.setOther(request.other() == null ? BigDecimal.ZERO : request.other());
        proforma.setTotal(proforma.getLines().stream().map(ProformaLine::getTotal)
                .reduce(proforma.getTransport().add(proforma.getOther()), BigDecimal::add));
        proforma.setNotes(request.notes() == null || request.notes().isBlank() ? null : request.notes().trim());
    }
}
