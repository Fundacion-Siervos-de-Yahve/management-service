package org.fundacionsiervos.management.product.controller;

import jakarta.validation.Valid;
import org.fundacionsiervos.management.product.dto.*;
import org.fundacionsiervos.management.product.service.ProductPriceHistoryService;
import org.fundacionsiervos.management.product.service.ProductService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/products")
public class ProductController {
    private final ProductService productService;
    private final ProductPriceHistoryService priceHistoryService;

    public ProductController(ProductService productService, ProductPriceHistoryService priceHistoryService) {
        this.productService = productService;
        this.priceHistoryService = priceHistoryService;
    }

    @GetMapping
    public ResponseEntity<List<ProductResponseDTO>> getAllProducts(
            @RequestParam(required = false) Long supplierId,
            @RequestParam(required = false) String name) {
        if (name != null && !name.isBlank()) {
            return ResponseEntity.ok(productService.searchProducts(name, supplierId));
        }
        if (supplierId != null) {
            return ResponseEntity.ok(productService.getProductsBySupplierId(supplierId));
        }
        return ResponseEntity.ok(productService.getAllProducts());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponseDTO> getProductById(@PathVariable Long id) {
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @GetMapping("/{id}/price-history")
    public ResponseEntity<List<PriceHistoryResponseDTO>> getPriceHistory(@PathVariable Long id) {
        return ResponseEntity.ok(priceHistoryService.getHistory(id));
    }

    @PostMapping
    public ResponseEntity<ProductResponseDTO> createProduct(
            @Valid @RequestBody ProductRequestDTO productRequest
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(productService.createProduct(productRequest));
    }

    @PostMapping("/variants")
    public ResponseEntity<ProductResponseDTO> createVariant(
            @Valid @RequestBody CreateVariantRequestDTO request) {
        ProductResponseDTO created = productService.createVariant(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PatchMapping("/prices")
    public ResponseEntity<List<ProductResponseDTO>> updateProductPrices(
            @Valid @RequestBody UpdateProductPricesRequestDTO request) {
        return ResponseEntity.ok(productService.updatePrices(request));
    }

    @PatchMapping("/{id}/variant")
    public ResponseEntity<ProductResponseDTO> updateVariantLabel(
            @PathVariable Long id,
            @Valid @RequestBody UpdateVariantRequestDTO request) {
        ProductResponseDTO updated = productService.updateVariantLabel(id, request.variant());
        return ResponseEntity.ok(updated);
    }
}
