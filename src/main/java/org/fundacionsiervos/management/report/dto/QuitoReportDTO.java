package org.fundacionsiervos.management.report.dto;

import java.math.BigDecimal;
import java.util.List;

/** Monthly movement of the goods that come from Quito. Initial + entries - exits - sold = final. */
public record QuitoReportDTO(String period, List<Row> rows, int totalSold, BigDecimal totalSoldValue) {
    public record Row(String fullCode, String quitoCode, String name, String variant, int initialStock, int entries,
                      int otherExits, int sold, BigDecimal soldValue, int finalStock, BigDecimal unitPrice) {}
}
