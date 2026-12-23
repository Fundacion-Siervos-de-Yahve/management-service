package org.fundacionsiervos.management.sale.controller;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.sale.dto.BankAccountDTO;
import org.fundacionsiervos.management.sale.service.PaymentService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.List;

@RestController
@RequiredArgsConstructor
public class PaymentController {
    private final PaymentService paymentService;

    @GetMapping("/bank-accounts")
    public List<BankAccountDTO> bankAccounts() {
        return paymentService.bankAccounts();
    }

    @PostMapping(value = "/payments/{id}/receipt", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Void> attachReceipt(@PathVariable Long id, @RequestParam("file") MultipartFile file) {
        paymentService.attachReceipt(id, file);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/payments/{id}/receipt")
    public ResponseEntity<byte[]> receipt(@PathVariable Long id) {
        PaymentService.Receipt receipt = paymentService.receipt(id);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(receipt.type()))
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.inline()
                        .filename(receipt.name(), StandardCharsets.UTF_8).build().toString())
                .header("X-Content-Type-Options", "nosniff")
                .body(receipt.content());
    }
}
