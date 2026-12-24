package org.fundacionsiervos.management.document.service;

import org.fundacionsiervos.management.document.engine.CellStyle;
import org.fundacionsiervos.management.document.engine.CellStyle.Border;
import org.fundacionsiervos.management.document.engine.CellStyle.Format;
import org.fundacionsiervos.management.document.engine.Sheet;
import org.fundacionsiervos.management.report.dto.QuitoReportDTO;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.Locale;

/** The monthly report sent to Quito. */
final class QuitoReportDocument {
    private static final double[] WIDTHS = {10, 40, 9, 9, 9, 11, 12, 9, 16};
    private static final float LINE_HEIGHT = 15f;
    private static final int MONEY_SCALE = 2;
    private static final Locale SPANISH = Locale.forLanguageTag("es");
    private static final CellStyle TITLE = Styles.BOLD.size(12).center().boxed();
    private static final CellStyle HEADER = Styles.BOLD.size(10).center().boxed().fill(CellStyle.Fill.GREEN).wrapped();
    private static final CellStyle CELL = Styles.TEXT.boxed();

    private QuitoReportDocument() {}

    static Sheet build(YearMonth month, QuitoReportDTO report) {
        String period = month.getMonth().getDisplayName(TextStyle.FULL, SPANISH).toUpperCase(SPANISH) + " " + month.getYear();
        Sheet sheet = new Sheet("Quito", WIDTHS);
        sheet.row(18).cell("CENTRO NEOCATECUMENAL - GUAYAQUIL , ECUADOR", WIDTHS.length, TITLE);
        sheet.row(16).cell("COOP. FRANCISCO JACOME MZ.266 SOLAR #3  fono 2254366   0981474239 (P. Julián 2259839)",
                WIDTHS.length, TITLE.size(10));
        sheet.row(18).cell("REPORTE DE VENTAS DEL MES " + period, WIDTHS.length, TITLE);
        sheet.row(30).cell("", HEADER).cell("DESCRIPCION", HEADER).cell("Saldo Inicial", HEADER)
                .cell("Ingr/Egres", HEADER).cell("Vendidos", HEADER).cell("Valor $ Unitario", HEADER)
                .cell("Valor $ Total", HEADER).cell("Stock", HEADER).cell("Observaciones", HEADER);
        for (QuitoReportDTO.Row row : report.rows()) {
            int net = row.entries() - row.otherExits();
            BigDecimal unit = row.sold() > 0
                    ? row.soldValue().divide(BigDecimal.valueOf(row.sold()), MONEY_SCALE, RoundingMode.HALF_UP)
                    : row.unitPrice();
            String name = row.variant() == null ? row.name() : row.name() + " (" + row.variant() + ")";
            sheet.row(LINE_HEIGHT).cell(row.quitoCode(), CELL.asBold()).cell(name, CELL)
                    .cell(row.initialStock(), CELL.end()).cell(net == 0 ? "" : net, CELL.end())
                    .cell(row.sold(), CELL.end()).cell(unit, CELL.format(Format.DECIMAL))
                    .cell(row.soldValue(), CELL.format(Format.DECIMAL)).cell(row.finalStock(), CELL.end()).cell("", CELL);
        }
        CellStyle label = Styles.BOLD.size(10).end();
        CellStyle money = Styles.BOLD.size(10).format(Format.MONEY);
        sheet.row().cell("TOTAL VENTAS " + period, 6, label).cell(report.totalSoldValue(), money);
        sheet.row().cell("SUBTOTAL", 6, label)
                .cell(report.totalSoldValue(), money.borders(Border.NONE, Border.NONE, Border.NONE, Border.MEDIUM));
        // Written by hand every month: the expenses credited to Guayaquil.
        sheet.row().cell("(-)Valor acreditado Gastos " + period + " CNC Gye", 6, Styles.TEXT.size(10).end())
                .cell("", money.fill(CellStyle.Fill.BLUE));
        sheet.row(18).cell("Dep. Cta.", 2, Styles.BOLD.size(10)).cell("TOTAL " + period, 4, label)
                .cell(report.totalSoldValue(), money.size(12));
        return sheet;
    }
}
