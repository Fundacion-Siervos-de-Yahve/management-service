package org.fundacionsiervos.management.inventory.dto;

/** Created exit plus the product stock before and after the operation. */
public record InventoryExitResponseDTO(
        InventoryMovementResponseDTO movement,
        int previousStock,
        int currentStock
) {}
