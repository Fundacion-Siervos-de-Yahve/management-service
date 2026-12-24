package org.fundacionsiervos.management.document.service;

import org.fundacionsiervos.management.document.engine.CellStyle;
import org.fundacionsiervos.management.document.engine.CellStyle.Border;
import org.fundacionsiervos.management.document.engine.CellStyle.Format;
import org.fundacionsiervos.management.document.engine.Sheet;
import org.fundacionsiervos.management.product.entity.AcquisitionType;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Objects;

/** The "1104 Inventarios" annex: balances of one modality, grouped by supplier and category. */
final class InventoryAnnexDocument {
    private static final double[] WIDTHS = {12, 52, 9, 11, 12.4, 8, 8, 17.5};
    private static final float LINE_HEIGHT = 15f;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy");
    private static final CellStyle HEADER = Styles.BOLD.size(10).center()
            .borders(Border.MEDIUM, Border.MEDIUM, Border.THIN, Border.THIN).wrapped();
    private static final CellStyle CELL = Styles.TEXT.boxed();
    private static final CellStyle GROUP = Styles.BOLD.boxed();

    record Line(String supplier, String category, String code, String name, long quantity, BigDecimal unitCost,
                BigDecimal total) {}

    private InventoryAnnexDocument() {}

    static Sheet build(AcquisitionType type, LocalDate date, List<Line> lines) {
        Sheet sheet = new Sheet(sheetName(type), WIDTHS);
        Letterhead.write(sheet, 1, 4, null, null);
        CellStyle title = Styles.BOLD.size(11).center();
        sheet.row().cell("1104 Inventarios", WIDTHS.length, title);
        sheet.row().cell(account(type), WIDTHS.length, title);
        sheet.row().cell("Saldos al " + date.format(DATE), WIDTHS.length, title);
        sheet.row(30).cell("Código", HEADER).cell("Artículo", HEADER).cell("QTY", HEADER)
                .cell("Costo Unitario", HEADER).cell("Total", HEADER).cell("Kardex", HEADER).cell("Físico", HEADER)
                .cell("Observaciones", HEADER);
        String supplier = null;
        String category = null;
        BigDecimal total = BigDecimal.ZERO;
        for (Line line : lines) {
            if (!Objects.equals(supplier, line.supplier())) {
                supplier = line.supplier();
                category = null;
                sheet.row(LINE_HEIGHT).cell(supplier, WIDTHS.length, GROUP);
            }
            if (!Objects.equals(category, line.category())) {
                category = line.category();
                sheet.row(LINE_HEIGHT).cell(category, WIDTHS.length, GROUP);
            }
            total = total.add(line.total());
            sheet.row(LINE_HEIGHT).cell(line.code(), CELL).cell(line.name(), CELL).cell(line.quantity(), CELL.center())
                    .cell(line.unitCost(), CELL.format(Format.DECIMAL)).cell(line.total(), CELL.format(Format.DECIMAL))
                    .cell("", CELL).cell("", CELL).cell("", CELL);
        }
        CellStyle last = Styles.BOLD.borders(Border.MEDIUM, Border.MEDIUM, Border.THIN, Border.THIN);
        sheet.row(18).cell("", last).cell("Total", last.end()).cell("", last).cell("", last)
                .cell(total, last.format(Format.DECIMAL)).cell("", last).cell("", last).cell("", last);
        return sheet;
    }

    private static String sheetName(AcquisitionType type) {
        return switch (type) {
            case QUITO -> "Quito";
            case GYE_CONSIGNACION -> "Consignacion";
            case GYE_COMPRADA -> "Comprada";
        };
    }

    private static String account(AcquisitionType type) {
        return switch (type) {
            case QUITO -> "110401 Merc. en Consign.-Tienda CNC-Quito";
            case GYE_CONSIGNACION -> "110402 Merc. en Consign.-Tienda CNC-Guayaquil";
            case GYE_COMPRADA -> "110403 Merc.-Tienda CNC-Guayaquil";
        };
    }
}
