package org.fundacionsiervos.management.supplier.service;

import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.supplier.component.SupplierCodeFormatter;
import org.fundacionsiervos.management.supplier.dto.SupplierRequestDTO;
import org.fundacionsiervos.management.supplier.dto.SupplierResponseDTO;
import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.fundacionsiervos.management.supplier.repository.SupplierRepository;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class SupplierService {
    private final SupplierRepository supplierRepository;
    private final SupplierCodeFormatter supplierCodeFormatter;

    public SupplierService(SupplierRepository supplierRepository, SupplierCodeFormatter supplierCodeFormatter) {
        this.supplierRepository = supplierRepository;
        this.supplierCodeFormatter = supplierCodeFormatter;
    }

    public SupplierResponseDTO createSupplier(SupplierRequestDTO supplierRequest) {
        String finalCode = generateSupplierCode(supplierRequest);

        Supplier newSupplier = supplierRepository.save(
                new Supplier(finalCode, supplierRequest.name())
        );

        log.info("New Supplier created {}", newSupplier.getCode());

        return SupplierResponseDTO.of(newSupplier, supplierRequest);
    }

    private String generateSupplierCode(SupplierRequestDTO supplierRequest) {
        int nextAvailableCode = getNextCode();

        if (supplierRequest.hasCode()) {
            int requestedNum = supplierCodeFormatter.extractNumericPart(supplierRequest.code());
            boolean exists = supplierRepository.existsById(supplierRequest.code());

            if (requestedNum >= nextAvailableCode && !exists) {
                nextAvailableCode = requestedNum;
            }
        }

        return supplierCodeFormatter.format(nextAvailableCode);
    }

    private int getNextCode() {
        String maxCode = supplierRepository.findMaxCode();
        return supplierCodeFormatter.extractNumericPart(maxCode) + 1;
    }

}
