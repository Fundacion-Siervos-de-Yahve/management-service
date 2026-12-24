package org.fundacionsiervos.management.change.controller;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.change.dto.ChangeDTO;
import org.fundacionsiervos.management.change.repository.ChangeLogRepository;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

/** Only administrators reach it (see the security configuration). */
@RestController
@RequestMapping("/changes")
@RequiredArgsConstructor
public class ChangeController {
    private final ChangeLogRepository repository;

    @GetMapping
    public List<ChangeDTO> changes(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return repository.findByChangedAtGreaterThanEqualAndChangedAtLessThanOrderByChangedAtDescIdDesc(
                from.atStartOfDay(), to.plusDays(1).atStartOfDay()).stream().map(ChangeDTO::from).toList();
    }
}
