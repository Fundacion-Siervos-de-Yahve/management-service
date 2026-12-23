package org.fundacionsiervos.management.obligation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.obligation.dto.ConsignedStockDTO;
import org.fundacionsiervos.management.obligation.dto.PaySupplierRequestDTO;
import org.fundacionsiervos.management.obligation.dto.SupplierCreditDTO;
import org.fundacionsiervos.management.obligation.service.ConsignedStockService;
import org.fundacionsiervos.management.obligation.dto.PendingSummaryDTO;
import org.fundacionsiervos.management.obligation.service.PendingSummaryService;
import org.fundacionsiervos.management.obligation.dto.ReceivableDTO;
import org.fundacionsiervos.management.obligation.service.ReceivableService;
import org.fundacionsiervos.management.obligation.dto.SupplierDebtDTO;
import org.fundacionsiervos.management.obligation.service.SupplierDebtService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/obligations")
@RequiredArgsConstructor
public class ObligationController {
    private final SupplierDebtService supplierDebtService;
    private final ReceivableService receivableService;
    private final PendingSummaryService pendingSummaryService;
    private final ConsignedStockService consignedStockService;

    @GetMapping("/suppliers")
    public List<SupplierDebtDTO> supplierDebts(@RequestParam(defaultValue = "false") boolean includePaid) {
        return supplierDebtService.findAll(includePaid);
    }

    @GetMapping("/suppliers/credits")
    public List<SupplierCreditDTO> supplierCredits() {
        return supplierDebtService.credits();
    }

    @PostMapping("/suppliers/pay")
    public ResponseEntity<Void> paySuppliers(@Valid @RequestBody PaySupplierRequestDTO request) {
        supplierDebtService.pay(request.lineIds(), request.date());
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/receivables")
    public List<ReceivableDTO> receivables() {
        return receivableService.findAll();
    }

    @GetMapping("/summary")
    public PendingSummaryDTO summary() {
        return pendingSummaryService.summary();
    }

    @GetMapping("/consigned")
    public List<ConsignedStockDTO> consigned() {
        return consignedStockService.findAll();
    }
}
