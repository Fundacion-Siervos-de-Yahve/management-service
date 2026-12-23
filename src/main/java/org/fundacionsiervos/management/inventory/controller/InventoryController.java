package org.fundacionsiervos.management.inventory.controller;

import java.time.Clock;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.inventory.dto.*;
import org.fundacionsiervos.management.inventory.service.InventoryExitService;
import org.fundacionsiervos.management.inventory.service.InventoryValuationService;
import org.fundacionsiervos.management.inventory.service.KardexService;
import org.fundacionsiervos.management.inventory.service.StockAsOfService;
import org.fundacionsiervos.management.inventory.service.StockQueryService;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.springframework.format.annotation.DateTimeFormat;
import java.time.LocalDate;
import org.fundacionsiervos.management.inventory.service.InventoryEntryService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/inventory")
@RequiredArgsConstructor
public class InventoryController {
    private final Clock clock;
    private final InventoryEntryService entryService;
    private final InventoryExitService exitService;
    private final StockQueryService stockQueryService;
    private final KardexService kardexService;
    private final StockAsOfService stockAsOfService;
    private final InventoryValuationService valuationService;

    @PostMapping("/entries")
    public ResponseEntity<List<InventoryMovementResponseDTO>> registerEntry(
            @Valid @RequestBody InventoryEntryRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(entryService.registerEntry(request));
    }

    @PostMapping("/exits")
    public ResponseEntity<List<InventoryExitResponseDTO>> registerExit(
            @Valid @RequestBody InventoryExitRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(exitService.registerExit(request));
    }

    @GetMapping("/stock/products/{productId}")
    public ResponseEntity<ProductStockResponseDTO> getStock(@PathVariable Long productId) {
        return ResponseEntity.ok(stockQueryService.getByProductId(productId));
    }

    @GetMapping("/stock")
    public ResponseEntity<List<ProductStockResponseDTO>> getStockByCode(
            @RequestParam Long supplierId, @RequestParam Long categoryId, @RequestParam String code) {
        return ResponseEntity.ok(stockQueryService.getByGroup(supplierId, categoryId, code));
    }

    @GetMapping("/kardex/products/{productId}")
    public ResponseEntity<KardexResponseDTO> getKardex(@PathVariable Long productId) {
        return ResponseEntity.ok(kardexService.getKardex(productId));
    }

    @GetMapping("/stock/as-of")
    public ResponseEntity<StockAsOfResponseDTO> getStockAsOf(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) AcquisitionType acquisitionType) {
        return ResponseEntity.ok(stockAsOfService.getStockAsOf(date == null ? LocalDate.now(clock) : date, supplierId, acquisitionType));
    }

    @GetMapping("/valuation")
    public ResponseEntity<ValuationResponseDTO> getValuation(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) AcquisitionType acquisitionType) {
        return ResponseEntity.ok(valuationService.valuate(date == null ? LocalDate.now(clock) : date, supplierId, acquisitionType));
    }
}
