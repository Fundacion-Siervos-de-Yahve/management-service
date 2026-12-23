package org.fundacionsiervos.management.sale.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.sale.dto.ProformaRequestDTO;
import org.fundacionsiervos.management.sale.dto.ProformaResponseDTO;
import org.fundacionsiervos.management.sale.service.ProformaService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/proformas")
@RequiredArgsConstructor
public class ProformaController {
    private final ProformaService proformaService;

    @GetMapping
    public List<ProformaResponseDTO> findAll() {
        return proformaService.findAll();
    }

    @GetMapping("/{id}")
    public ProformaResponseDTO findById(@PathVariable Long id) {
        return proformaService.findById(id);
    }

    @PostMapping
    public ResponseEntity<ProformaResponseDTO> create(@Valid @RequestBody ProformaRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(proformaService.create(request));
    }

    @PutMapping("/{id}")
    public ProformaResponseDTO update(@PathVariable Long id, @Valid @RequestBody ProformaRequestDTO request) {
        return proformaService.update(id, request);
    }
}
