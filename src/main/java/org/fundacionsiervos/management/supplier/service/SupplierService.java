package org.fundacionsiervos.management.supplier.service;

import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.supplier.dto.SupplierRequestDTO;
import org.fundacionsiervos.management.supplier.dto.SupplierResponseDTO;
import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.fundacionsiervos.management.supplier.repository.SupplierRepository;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class SupplierService {
    private SupplierRepository supplierRepository;

    public SupplierService (SupplierRepository supplierRepository) {
        this.supplierRepository = supplierRepository;
    }

    public SupplierResponseDTO createSupplier(SupplierRequestDTO supplierRequest) {
        String finalCode = generateSupplierCode(supplierRequest);

        Supplier newSupplier = supplierRepository.save(
                new Supplier(finalCode, supplierRequest.name())
        );

        log.info("New Supplier created {}", newSupplier);

        String warning = null;

        if (supplierRequest.hasCode() && !supplierRequest.code().equalsIgnoreCase(finalCode)) {
            warning = "El código solicitado '" + supplierRequest.code() + "' no pudo ser asignado. Se generó automáticamente el consecutivo disponible.";
        }

        return new SupplierResponseDTO(
                newSupplier.getCode(),
                newSupplier.getName(),
                warning
        );
    }

    private String generateSupplierCode(SupplierRequestDTO supplierRequest) {
        String maxCode = supplierRepository.findMaxCode();
        int lastCode = 0;

        if (maxCode != null) {
            lastCode = Integer.parseInt(maxCode.substring(2));
        }

        int newCode = lastCode + 1;

        if (supplierRequest.hasCode()) {
            int requestedNum = supplierRequest.getNumericValueFromCode();

            boolean exists = supplierRepository.existsById(supplierRequest.code());

            if (requestedNum >= newCode && !exists) {
                newCode = requestedNum;
            }
        }

        return "PR" + String.format("%02d", newCode);
    }
}
