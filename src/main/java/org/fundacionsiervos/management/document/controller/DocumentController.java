package org.fundacionsiervos.management.document.controller;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.document.service.DocumentFile;
import org.fundacionsiervos.management.document.service.DocumentFormat;
import org.fundacionsiervos.management.document.service.DocumentService;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.YearMonth;

/** Downloads of the documents the foundation prints, as PDF or Excel. */
@RestController
@RequestMapping("/documents")
@RequiredArgsConstructor
public class DocumentController {
    private final DocumentService documentService;

    @GetMapping("/sales/{id}")
    public ResponseEntity<byte[]> saleNote(@PathVariable Long id, @RequestParam DocumentFormat format) {
        return download(documentService.saleNote(id, format));
    }

    @GetMapping("/proformas/{id}")
    public ResponseEntity<byte[]> proforma(@PathVariable Long id, @RequestParam DocumentFormat format) {
        return download(documentService.proforma(id, format));
    }

    @GetMapping("/movements")
    public ResponseEntity<byte[]> movement(@RequestParam String code, @RequestParam DocumentFormat format) {
        return download(documentService.movement(code, format));
    }

    @GetMapping("/sales-report")
    public ResponseEntity<byte[]> salesReport(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                              @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                              @RequestParam(required = false) Long customerId,
                                              @RequestParam DocumentFormat format) {
        return download(documentService.salesReport(from, to, customerId, format));
    }

    @GetMapping("/quito-report")
    public ResponseEntity<byte[]> quitoReport(@RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth period,
                                              @RequestParam DocumentFormat format) {
        return download(documentService.quitoReport(period, format));
    }

    @GetMapping("/inventory")
    public ResponseEntity<byte[]> inventory(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                                            @RequestParam(required = false) Long supplierId,
                                            @RequestParam(required = false) AcquisitionType acquisitionType,
                                            @RequestParam DocumentFormat format) {
        return download(documentService.inventory(date, supplierId, acquisitionType, format));
    }

    @GetMapping("/kardex/{productId}")
    public ResponseEntity<byte[]> kardex(@PathVariable Long productId, @RequestParam DocumentFormat format) {
        return download(documentService.kardex(productId, format));
    }

    private ResponseEntity<byte[]> download(DocumentFile file) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, file.contentType())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.name(), StandardCharsets.UTF_8).build().toString())
                .body(file.content());
    }
}
