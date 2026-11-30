package org.fundacionsiervos.management.supplier.controller;

import jakarta.validation.Valid;
import org.fundacionsiervos.management.product.dto.ProductResponseDTO;
import org.fundacionsiervos.management.product.dto.UpdateProductRequestDTO;
import org.fundacionsiervos.management.product.service.ProductService;
import org.fundacionsiervos.management.supplier.dto.SupplierRequestDTO;
import org.fundacionsiervos.management.supplier.dto.SupplierResponseDTO;
import org.fundacionsiervos.management.supplier.service.SupplierService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/suppliers")
public class SupplierController {
    private final SupplierService supplierService;
    private final ProductService productService;

    public SupplierController(SupplierService supplierService, ProductService productService) {
        this.supplierService = supplierService;
        this.productService = productService;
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
        return ResponseEntity.ok().body(supplierService.getAllSuppliers());
    }

    @GetMapping("/{supplierId}/products")
    public ResponseEntity<List<ProductResponseDTO>> getProductsBySupplierId(@PathVariable Long supplierId) {
        return ResponseEntity.ok(productService.getProductsBySupplierId(supplierId));
    }


    @PutMapping("/{supplierId}")
    public ResponseEntity<SupplierResponseDTO> updateSupplier(
            @PathVariable Long supplierId,
            @Valid @RequestBody SupplierRequestDTO supplierRequest
    ) {
        return ResponseEntity.ok().body(supplierService.updateSupplier(supplierId, supplierRequest));
    }

    @PutMapping("/{supplierId}/categories/{categoryId}/products/{productCode}")
    public ResponseEntity<List<ProductResponseDTO>> updateProductGroup(
            @PathVariable Long supplierId,
            @PathVariable Long categoryId,
            @PathVariable String productCode,
            @Valid @RequestBody UpdateProductRequestDTO request) {
        List<ProductResponseDTO> updatedProducts = productService.updateProductGroup(supplierId, categoryId, productCode, request);
        return ResponseEntity.ok(updatedProducts);
    }
}
