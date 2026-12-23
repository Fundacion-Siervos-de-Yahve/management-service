package org.fundacionsiervos.management.report.controller;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.report.dto.PaymentLineDTO;
import org.fundacionsiervos.management.report.dto.QuitoReportDTO;
import org.fundacionsiervos.management.report.service.PaymentsReportService;
import org.fundacionsiervos.management.report.dto.SoldLineDTO;
import org.fundacionsiervos.management.report.service.SalesReportService;
import org.fundacionsiervos.management.report.service.QuitoReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/reports")
@RequiredArgsConstructor
public class ReportController {
    private final QuitoReportService quitoReportService;
    private final SalesReportService salesReportService;
    private final PaymentsReportService paymentsReportService;

    @GetMapping("/quito")
    public QuitoReportDTO quito(@RequestParam @DateTimeFormat(pattern = "yyyy-MM") YearMonth period) {
        return quitoReportService.report(period);
    }

    @GetMapping("/sales")
    public List<SoldLineDTO> sales(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                   @RequestParam(required = false) Long customerId) {
        return salesReportService.sold(from, to, customerId);
    }

    @GetMapping("/payments")
    public List<PaymentLineDTO> payments(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                         @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return paymentsReportService.received(from, to);
    }
}
