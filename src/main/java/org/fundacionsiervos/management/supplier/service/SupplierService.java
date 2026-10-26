package org.fundacionsiervos.management.supplier.service;

import lombok.extern.slf4j.Slf4j;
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

    public SupplierService(SupplierRepository supplierRepository, SupplierCodeFormatter supplierCodeFormatter) {
        this.supplierRepository = supplierRepository;
        this.supplierCodeFormatter = supplierCodeFormatter;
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
                .map(supplier -> SupplierResponseDTO.of(supplier))
                .toList();
    }

    @Transactional
    public SupplierResponseDTO updateSupplier(Long id, SupplierRequestDTO supplierRequestDTO) {
        Supplier supplier = supplierRepository.findById(id)
                .orElseThrow(() -> new SupplierNotFoundException(id));

        if (supplierRequestDTO.hasCode()) {
            String requestedCode = supplierRequestDTO.code();

            if (!supplier.getCode().equalsIgnoreCase(requestedCode)
                    && supplierRepository.existsByCode(requestedCode)) {
                throw new SupplierCodeAlreadyExistsException(requestedCode);
            }

            supplier.setCode(requestedCode);
        }

        supplier.setName(supplierRequestDTO.name());

        return SupplierResponseDTO.of(supplier);
    }

    private String generateSupplierCode(SupplierRequestDTO supplierRequest) {
        int nextAvailableNumber = getNextCode();

        if (supplierRequest.hasCode()) {
            int requestedNum = supplierCodeFormatter.extractNumericPart(supplierRequest.code());
            boolean exists = supplierRepository.existsByCode(supplierRequest.code());

            if (requestedNum >= nextAvailableNumber && !exists) {
                nextAvailableNumber = requestedNum;
            }
        }

        return supplierCodeFormatter.format(nextAvailableNumber);
    }

    private int getNextCode() {
        String maxCode = supplierRepository.findMaxCode();

        if (maxCode == null) {
            return 1;
        }

        return supplierCodeFormatter.extractNumericPart(maxCode) + 1;
    }

}
