package org.fundacionsiervos.management.inventory.dto;

import java.util.List;

public record KardexResponseDTO(
        Long productId,
        String code,
        String name,
        String variant,
        List<KardexEntryDTO> movements,
        int finalBalance
) {}
