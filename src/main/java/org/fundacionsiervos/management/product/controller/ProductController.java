package org.fundacionsiervos.management.product.controller;

import jakarta.validation.Valid;
import org.fundacionsiervos.management.product.dto.ProductRequestDTO;
import org.fundacionsiervos.management.product.dto.ProductResponseDTO;
import org.fundacionsiervos.management.product.dto.UpdateProductPricesRequestDTO;
import org.fundacionsiervos.management.product.dto.UpdateProductRequestDTO;
import org.fundacionsiervos.management.product.service.ProductService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/products")
public class ProductController {
    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    public ResponseEntity<List<ProductResponseDTO>> getAllProducts(
            @RequestParam(required = false) Long supplierId) {
        if (supplierId != null) {
            return ResponseEntity.ok(productService.getProductsBySupplierId(supplierId));
        }
        return ResponseEntity.ok(productService.getAllProducts());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponseDTO> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @PostMapping
    public ResponseEntity<ProductResponseDTO> createProduct(
            @Valid @RequestBody ProductRequestDTO productRequest
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.createProduct(productRequest));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ProductResponseDTO> updateProduct(
            @PathVariable Long id,
            @Valid @RequestBody UpdateProductRequestDTO request) {
        return ResponseEntity.ok(productService.updateProduct(id, request));
    }

    @PatchMapping("/prices")
    public ResponseEntity<List<ProductResponseDTO>> updateProductPrices(
            @Valid @RequestBody UpdateProductPricesRequestDTO request) {
        return ResponseEntity.ok(productService.updatePrices(request));
    }
}
