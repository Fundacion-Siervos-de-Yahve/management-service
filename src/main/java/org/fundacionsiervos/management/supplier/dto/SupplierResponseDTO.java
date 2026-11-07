package org.fundacionsiervos.management.supplier.dto;

import org.fundacionsiervos.management.supplier.entity.Supplier;

import static org.fundacionsiervos.management.common.GlobalConstants.CODE_AUTO_GENERATED_WARNING;

public record SupplierResponseDTO (
        Long id,
        String code,
        String name,
        String warning
) {
    public static SupplierResponseDTO of(Supplier supplier) {
        return new SupplierResponseDTO(
                supplier.getId(),
                supplier.getCode(),
                supplier.getName(),
                null
        );
    }

    public static SupplierResponseDTO ofCreated(Supplier supplier, SupplierRequestDTO request) {
        String warning = null;

        if (request.hasCode() && !request.code().equalsIgnoreCase(supplier.getCode())) {
            warning = String.format(CODE_AUTO_GENERATED_WARNING, request.code());
        }

        return new SupplierResponseDTO(supplier.getId(), supplier.getCode(), supplier.getName(), warning);
    }
}
