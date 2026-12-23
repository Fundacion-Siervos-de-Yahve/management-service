package org.fundacionsiervos.management.document.controller;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.document.service.DocumentFile;
import org.fundacionsiervos.management.document.service.DocumentFormat;
import org.fundacionsiervos.management.document.service.DocumentService;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;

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

    private ResponseEntity<byte[]> download(DocumentFile file) {
        return ResponseEntity.ok()
                .header(HttpHeaders.CONTENT_TYPE, file.contentType())
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.attachment().filename(file.name(), StandardCharsets.UTF_8).build().toString())
                .body(file.content());
    }
}
