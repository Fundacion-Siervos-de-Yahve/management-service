package org.fundacionsiervos.management.supplier.service;

import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.common.code.CodeGenerator;
import org.fundacionsiervos.management.supplier.component.SupplierCodeFormatter;
import org.fundacionsiervos.management.supplier.dto.SupplierRequestDTO;
import org.fundacionsiervos.management.supplier.dto.SupplierResponseDTO;
import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.fundacionsiervos.management.supplier.exception.SupplierCodeAlreadyExistsException;
import org.fundacionsiervos.management.supplier.exception.SupplierNotFoundException;
import org.fundacionsiervos.management.supplier.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
public class SupplierService {
    private final SupplierRepository supplierRepository;
    private final SupplierCodeFormatter supplierCodeFormatter;
    private final CodeGenerator codeGenerator;
    private final SupplierCategoryService supplierCategoryService;

    public SupplierService(SupplierRepository supplierRepository, SupplierCodeFormatter supplierCodeFormatter, CodeGenerator codeGenerator, SupplierCategoryService supplierCategoryService) {
        this.supplierRepository = supplierRepository;
        this.supplierCodeFormatter = supplierCodeFormatter;
        this.codeGenerator = codeGenerator;
        this.supplierCategoryService = supplierCategoryService;
    }

    @Transactional
    public SupplierResponseDTO createSupplier(SupplierRequestDTO supplierRequest) {
        String finalCode = generateSupplierCode(supplierRequest);

        Supplier newSupplier = supplierRepository.save(
                new Supplier(finalCode, supplierRequest.name())
        );

        log.info("New Supplier created {}", newSupplier.getCode());

        return SupplierResponseDTO.ofCreated(newSupplier, supplierRequest);
    }

    @Transactional(readOnly = true)
    public List<SupplierResponseDTO> getAllSuppliers() {
        log.info("Fetching all suppliers");

        return supplierRepository.findAll()
                .stream()
                .map(SupplierResponseDTO::of)
                .toList();
    }

    public Supplier getSupplier(Long id) {
        log.info("Fetching supplier by id");

        return supplierRepository.findById(id)
                .orElseThrow(() -> new SupplierNotFoundException(id));
    }

    @Transactional
    public SupplierResponseDTO updateSupplier(Long id, SupplierRequestDTO supplierRequestDTO) {
        Supplier supplier = getSupplier(id);

        if (supplierRequestDTO.hasCode()) {
            String requestedCode = supplierRequestDTO.code();

            if (!supplier.getCode().equalsIgnoreCase(requestedCode)
                    && supplierRepository.existsByCode(requestedCode)) {
                throw new SupplierCodeAlreadyExistsException(requestedCode);
            }

            supplier.setCode(requestedCode);
            supplierCategoryService.updateCodesBySupplier(id, requestedCode);
        }

        supplier.setName(supplierRequestDTO.name());

        return SupplierResponseDTO.of(supplier);
    }

    private String generateSupplierCode(SupplierRequestDTO supplierRequest) {
        return codeGenerator.generate(
                supplierRequest.hasCode() ? supplierRequest.code() : null,
                getNextCode(),
                supplierRepository::existsByCode,
                supplierCodeFormatter
        );
    }

    private int getNextCode() {
        Integer maxNumericCode = supplierRepository.findMaxNumericCode();
        return maxNumericCode == null ? 1 : maxNumericCode + 1;
    }

}
