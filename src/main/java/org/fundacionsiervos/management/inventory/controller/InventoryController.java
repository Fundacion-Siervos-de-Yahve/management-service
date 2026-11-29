package org.fundacionsiervos.management.inventory.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.inventory.dto.InventoryEntryRequestDTO;
import org.fundacionsiervos.management.inventory.dto.InventoryMovementResponseDTO;
import org.fundacionsiervos.management.inventory.service.InventoryEntryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {
    private final InventoryEntryService entryService;

    @PostMapping("/entries")
    public ResponseEntity<List<InventoryMovementResponseDTO>> registerEntry(
            @Valid @RequestBody InventoryEntryRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(entryService.registerEntry(request));
    }
}
