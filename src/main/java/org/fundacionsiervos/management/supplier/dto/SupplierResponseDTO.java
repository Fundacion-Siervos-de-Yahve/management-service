package org.fundacionsiervos.management.supplier.dto;

import org.fundacionsiervos.management.supplier.entity.Supplier;

import static org.fundacionsiervos.management.common.GlobalConstants.CODE_AUTO_GENERATED_WARNING;

public record SupplierResponseDTO (
        Long id,
        String code,
        String name,
        String nationalId,
        String address,
        String phone,
        String notes,
        String warning
) {
    public static SupplierResponseDTO of(Supplier supplier) {
        return of(supplier, null);
    }

    private static SupplierResponseDTO of(Supplier supplier, String warning) {
        return new SupplierResponseDTO(supplier.getId(), supplier.getCode(), supplier.getName(), supplier.getNationalId(),
                supplier.getAddress(), supplier.getPhone(), supplier.getNotes(), warning);
    }

    public static SupplierResponseDTO ofCreated(Supplier supplier, SupplierRequestDTO request) {
        String warning = null;

        if (request.hasCode() && !request.code().equalsIgnoreCase(supplier.getCode())) {
            warning = String.format(CODE_AUTO_GENERATED_WARNING, request.code());
        }

        return of(supplier, warning);
    }
}
