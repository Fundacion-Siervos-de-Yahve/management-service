package org.fundacionsiervos.management.supplier.dto;

import org.fundacionsiervos.management.supplier.entity.Supplier;

public record SupplierResponseDTO (
        Long id,
        String code,
        String name,
        String warning
) {
    private static final String WARNING_TEMPLATE =
            "El código solicitado '%s' no pudo ser asignado. " +
            "Se generó automáticamente el consecutivo disponible.";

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

        if (request != null && request.hasCode() && !request.code().equalsIgnoreCase(supplier.getCode())) {
            warning = String.format(WARNING_TEMPLATE, request.code());
        }

        return new SupplierResponseDTO(supplier.getId(), supplier.getCode(), supplier.getName(), warning);
    }
}
