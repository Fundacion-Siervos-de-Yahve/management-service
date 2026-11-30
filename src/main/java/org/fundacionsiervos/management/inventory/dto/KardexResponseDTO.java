package org.fundacionsiervos.management.inventory.dto;

import java.math.BigDecimal;
import java.util.List;

public record KardexResponseDTO(
        Long productId,
        String code,
        String fullCode,
        String name,
        String variant,
        List<KardexEntryDTO> movements,
        int finalBalance,
        BigDecimal finalValue
) {}
