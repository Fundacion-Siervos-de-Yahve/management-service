package org.fundacionsiervos.management.obligation.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.obligation.dto.PaySupplierRequestDTO;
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

    @GetMapping("/suppliers")
    public List<SupplierDebtDTO> supplierDebts(@RequestParam(defaultValue = "false") boolean includePaid) {
        return supplierDebtService.findAll(includePaid);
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
}
