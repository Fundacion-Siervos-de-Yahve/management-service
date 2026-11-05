package org.fundacionsiervos.management.category.dto;

import org.fundacionsiervos.management.category.entity.Category;

import static org.fundacionsiervos.management.common.GlobalConstants.CODE_AUTO_GENERATED_WARNING;

public record CategoryResponseDTO (
        Long id,
        String code,
        String name,
        String warning
){
    public static CategoryResponseDTO of (Category category) {
        return new CategoryResponseDTO(
                category.getId(),
                category.getCode(),
                category.getName(),
                null
        );
    }

    public static CategoryResponseDTO ofCreated(Category category, CategoryRequestDTO request) {
        String warning = null;

        if (request.hasCode() && !request.code().equalsIgnoreCase(category.getCode())) {
            warning = String.format(CODE_AUTO_GENERATED_WARNING, request.code());
        }

        return new CategoryResponseDTO(category.getId(), category.getCode(), category.getName(), warning);
    }
}
