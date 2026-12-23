package org.fundacionsiervos.management.inventory.controller;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.inventory.dto.*;
import org.fundacionsiervos.management.inventory.service.ClosingService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/inventory/closings")
@RequiredArgsConstructor
public class ClosingController {
    private final ClosingService closingService;

    @GetMapping
    public List<ClosingSummaryDTO> findAll() {
        return closingService.findAll();
    }

    @GetMapping("/status")
    public ClosingStatusDTO status() {
        return closingService.status();
    }

    @GetMapping("/{id}")
    public ClosingDetailDTO findById(@PathVariable Long id) {
        return closingService.findById(id);
    }

    @PostMapping
    public ResponseEntity<ClosingSummaryDTO> close(@Valid @RequestBody ClosingRequestDTO request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(closingService.close(request.period()));
    }
}
