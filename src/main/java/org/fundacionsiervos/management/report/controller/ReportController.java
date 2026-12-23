package org.fundacionsiervos.management.report.controller;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.report.dto.QuitoReportDTO;
import org.fundacionsiervos.management.report.service.QuitoReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.YearMonth;

@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportController {
    private final QuitoReportService quitoReportService;

    @GetMapping("/quito")
    public QuitoReportDTO quito(@RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth period) {
        return quitoReportService.report(period);
    }
}
