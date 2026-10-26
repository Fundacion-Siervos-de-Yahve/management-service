package org.fundacionsiervos.management.supplier.controller;

import jakarta.validation.Valid;
import org.fundacionsiervos.management.supplier.dto.SupplierRequestDTO;
import org.fundacionsiervos.management.supplier.dto.SupplierResponseDTO;
import org.fundacionsiervos.management.supplier.service.SupplierService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController()
@RequestMapping("/suppliers")
public class SupplierController {
    private SupplierService supplierService;

    public SupplierController(SupplierService supplierService) {
        this.supplierService = supplierService;
    }

    @PostMapping
    public ResponseEntity<SupplierResponseDTO> createSupplier (
            @Valid @RequestBody SupplierRequestDTO supplierRequest
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(supplierService.createSupplier(supplierRequest));
    }

    @GetMapping
    public ResponseEntity<List<SupplierResponseDTO>> getAllSuppliers() {
        return ResponseEntity.status(HttpStatus.OK)
                .body(supplierService.getAllSuppliers());
    }

    @PutMapping("/{supplierId}")
    public ResponseEntity<SupplierResponseDTO> updateSupplier(
            @PathVariable Long supplierId,
            @Valid @RequestBody SupplierRequestDTO supplierRequest) {

        return ResponseEntity.status(HttpStatus.OK)
                .body(supplierService.updateSupplier(supplierId, supplierRequest));
    }
}
