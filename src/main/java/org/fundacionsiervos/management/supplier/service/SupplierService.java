package org.fundacionsiervos.management.supplier.service;

import org.fundacionsiervos.management.change.service.Snapshots;
import org.fundacionsiervos.management.change.service.ChangeLogger;
import org.fundacionsiervos.management.change.entity.ChangedEntity;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.common.code.CodeGenerator;
import org.fundacionsiervos.management.supplier.component.SupplierCodeFormatter;
import org.fundacionsiervos.management.supplier.dto.SupplierRequestDTO;
import org.fundacionsiervos.management.supplier.dto.SupplierResponseDTO;
import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.fundacionsiervos.management.supplier.exception.QuitoSupplierProtectedException;
import org.fundacionsiervos.management.supplier.exception.SupplierCodeAlreadyExistsException;
import org.fundacionsiervos.management.supplier.exception.SupplierNotFoundException;
import org.fundacionsiervos.management.supplier.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.fundacionsiervos.management.common.GlobalConstants.QUITO_SUPPLIER_CODE;

@Slf4j
@Service
public class SupplierService {
    private final SupplierRepository supplierRepository;
    private final SupplierCodeFormatter supplierCodeFormatter;
    private final CodeGenerator codeGenerator;
    private final ChangeLogger changeLogger;

    public SupplierService(SupplierRepository supplierRepository, SupplierCodeFormatter supplierCodeFormatter, CodeGenerator codeGenerator,
                           ChangeLogger changeLogger) {
        this.supplierRepository = supplierRepository;
        this.supplierCodeFormatter = supplierCodeFormatter;
        this.codeGenerator = codeGenerator;
        this.changeLogger = changeLogger;
    }

    @Transactional
    public SupplierResponseDTO createSupplier(SupplierRequestDTO supplierRequest) {
        String finalCode = generateSupplierCode(supplierRequest);

        Supplier newSupplier = new Supplier(finalCode, supplierRequest.name());
        setContact(newSupplier, supplierRequest);
        supplierRepository.save(newSupplier);
        changeLogger.created(ChangedEntity.SUPPLIER, newSupplier.getId(), newSupplier.getName());

        log.info("New Supplier created {}", newSupplier.getCode());

        return SupplierResponseDTO.ofCreated(newSupplier, supplierRequest);
    }

    @Transactional(readOnly = true)
    public List<SupplierResponseDTO> getAllSuppliers() {
        log.debug("Fetching all suppliers");

        return supplierRepository.findAllOrderedByCode()
                .stream()
                .map(SupplierResponseDTO::of)
                .toList();
    }

    public Supplier getSupplier(Long id) {
        log.debug("Fetching supplier by id={}", id);

        return supplierRepository.findById(id)
                .orElseThrow(() -> new SupplierNotFoundException(id));
    }

    @Transactional
    public SupplierResponseDTO updateSupplier(Long id, SupplierRequestDTO supplierRequestDTO) {
        Supplier supplier = getSupplier(id);

        if (QUITO_SUPPLIER_CODE.equals(supplier.getCode())) {
            log.warn("Attempt to modify the fixed Quito supplier: id={}", id);
            throw new QuitoSupplierProtectedException();
        }

        var before = Snapshots.of(supplier);
        if (supplierRequestDTO.hasCode()) {
            String requestedCode = supplierRequestDTO.code();

            if (!supplier.getCode().equalsIgnoreCase(requestedCode)
                    && supplierRepository.existsByCode(requestedCode)) {
                throw new SupplierCodeAlreadyExistsException(requestedCode);
            }

            supplier.setCode(requestedCode);
        }

        supplier.setName(supplierRequestDTO.name());
        setContact(supplier, supplierRequestDTO);
        changeLogger.changed(ChangedEntity.SUPPLIER, id, supplier.getName(), before, Snapshots.of(supplier));
        log.info("Supplier updated: id={}, code={}", id, supplier.getCode());

        return SupplierResponseDTO.of(supplier);
    }

    private void setContact(Supplier supplier, SupplierRequestDTO request) {
        supplier.setContact(blankToNull(request.nationalId()), blankToNull(request.address()),
                blankToNull(request.phone()), blankToNull(request.notes()));
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.strip();
    }

    private String generateSupplierCode(SupplierRequestDTO supplierRequest) {
        return codeGenerator.generate(
                supplierRequest.hasCode() ? supplierRequest.code() : null,
                codeGenerator.usedNumbers(supplierRepository.findAllCodes(), supplierCodeFormatter),
                supplierCodeFormatter
        );
    }

}
