package org.fundacionsiervos.management.sale.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.sale.dto.PaymentRequestDTO;
import org.fundacionsiervos.management.sale.dto.RefundRequestDTO;
import org.fundacionsiervos.management.sale.dto.SaleRequestDTO;
import org.fundacionsiervos.management.sale.dto.SaleResponseDTO;
import org.fundacionsiervos.management.sale.dto.SaleReturnRequestDTO;
import org.fundacionsiervos.management.sale.service.SaleReturnService;
import org.fundacionsiervos.management.sale.service.SaleService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/sales")
@RequiredArgsConstructor
public class SaleController {
    private final SaleService saleService;
    private final SaleReturnService saleReturnService;

    @GetMapping
    public List<SaleResponseDTO> findAll() {
        return saleService.findAll();
    }

    /** Units reserved by payment plans, by article id. */
    @GetMapping("/reserved")
    public Map<Long, Long> reserved() {
        return saleService.reservedQuantities();
    }

    @GetMapping("/{id}")
    public SaleResponseDTO findById(@PathVariable Long id) {
        return saleService.findById(id);
    }

    @PostMapping
    public ResponseEntity<SaleResponseDTO> create(@Valid @RequestBody SaleRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(saleService.create(request));
    }

    @PostMapping("/{id}/payments")
    public SaleResponseDTO addPayment(@PathVariable Long id, @Valid @RequestBody PaymentRequestDTO request) {
        return saleService.addPayment(id, request);
    }

    @PostMapping("/{id}/returns")
    public SaleResponseDTO addReturn(@PathVariable Long id, @Valid @RequestBody SaleReturnRequestDTO request) {
        return saleReturnService.register(id, request);
    }

    @PostMapping("/{id}/cancel")
    public SaleResponseDTO cancel(@PathVariable Long id, @RequestBody(required = false) RefundRequestDTO refund) {
        return saleService.cancel(id, refund);
    }
}
