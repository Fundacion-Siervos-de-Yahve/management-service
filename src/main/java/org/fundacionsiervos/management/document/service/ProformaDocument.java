package org.fundacionsiervos.management.document.service;

import org.fundacionsiervos.management.document.engine.CellStyle;
import org.fundacionsiervos.management.document.engine.CellStyle.Border;
import org.fundacionsiervos.management.document.engine.Sheet;
import org.fundacionsiervos.management.sale.entity.BankAccount;
import org.fundacionsiervos.management.sale.entity.Proforma;
import org.fundacionsiervos.management.sale.entity.ProformaLine;

import java.util.List;

final class ProformaDocument {
    private static final double[] WIDTHS = {13, 48.4, 12.4, 12.7, 13.3};
    private static final int MINIMUM_LINES = 10;
    private static final float LINE_HEIGHT = 18f;

    private ProformaDocument() {}

    static Sheet build(Proforma proforma, List<BankAccount> accounts) {
        String code = "%03d-%d".formatted(proforma.getNumber(), proforma.getYear());
        Sheet sheet = new Sheet("PROFORMA " + code, WIDTHS).onOnePage();
        Letterhead.write(sheet, 1, 2, "PROFORMA", code);
        sheet.gap(20);
        CustomerBlock.write(sheet, proforma.getDate(), proforma.getCustomer());
        sheet.row().cell("CÓDIGO", Styles.HEADER).cell("DESCRIPCIÓN", Styles.HEADER).cell("CANTIDAD", Styles.HEADER)
                .cell("P. UNITARIO", Styles.HEADER).cell("TOTAL", Styles.HEADER);
        for (ProformaLine line : proforma.getLines()) {
            String name = line.getVariant() == null ? line.getName() : line.getName() + " (" + line.getVariant() + ")";
            sheet.row(LINE_HEIGHT).cell(Styles.shortCode(line.getFullCode()), Styles.CODE).cell(name, Styles.BOXED)
                    .cell(line.getQuantity(), Styles.BOXED_CENTER).cell(line.getUnitPrice(), Styles.MONEY)
                    .cell(line.getTotal(), Styles.MONEY);
        }
        for (int i = proforma.getLines().size(); i < MINIMUM_LINES; i++) {
            sheet.row(LINE_HEIGHT).cell("", Styles.BOXED).cell("", Styles.BOXED).cell("", Styles.BOXED)
                    .cell("", Styles.BOXED).cell("", Styles.BOXED);
        }
        CellStyle warning = Styles.BOLD.size(11).boxed().fill(CellStyle.Fill.YELLOW);
        sheet.row(22).cell("NOTA: LOS VALORES DETALLADOS PUEDEN VARIAR", 3, warning).cell("TOTAL", warning.center())
                .cell(proforma.getTotal(), warning.format(CellStyle.Format.MONEY));
        sheet.row().cell("Forma de pago", Styles.LEFT_EDGE).cell("Efectivo", Styles.TEXT).skip(2).cell("", Styles.RIGHT_EDGE);
        for (int i = 0; i < accounts.size(); i++) {
            sheet.row().cell("", Styles.LEFT_EDGE)
                    .cell(AccountText.describe(accounts.get(i)), i == 0 ? Styles.TEXT.fill(CellStyle.Fill.YELLOW) : Styles.TEXT)
                    .skip(2).cell("", Styles.RIGHT_EDGE);
        }
        CellStyle amount = Styles.TEXT.borders(Border.NONE, Border.THIN, Border.NONE, Border.THIN).format(CellStyle.Format.DECIMAL);
        sheet.row().cell("Otros", Styles.LEFT_EDGE).skip(3)
                .cell(proforma.getOther().signum() == 0 ? "" : proforma.getOther(), amount);
        sheet.row().cell("Transporte", Styles.LEFT_EDGE).skip(3)
                .cell(proforma.getTransport().signum() == 0 ? "" : proforma.getTransport(), amount);
        CellStyle total = Styles.BOLD.size(11).fill(CellStyle.Fill.ORANGE);
        sheet.row(20).cell("Total", total).skip(3)
                .cell(proforma.getTotal(), total.format(CellStyle.Format.DECIMAL));
        if (proforma.getNotes() != null) {
            sheet.row().cell("Observaciones:", Styles.LEFT_EDGE).cell(proforma.getNotes(), 3, Styles.TEXT)
                    .cell("", Styles.RIGHT_EDGE);
        }
        sheet.row(30).cell("", Styles.LEFT_EDGE).skip(3).cell("", Styles.RIGHT_EDGE);
        CellStyle signature = Styles.TEXT.size(8).borders(Border.NONE, Border.THIN, Border.NONE, Border.NONE);
        sheet.row(30).cell("", signature.borders(Border.NONE, Border.THIN, Border.THIN, Border.NONE))
                .cell("FIRMA AUTORIZADA", signature).cell("", signature).cell("RECIBÍ CONFORME", 2, signature.borders(Border.NONE, Border.THIN, Border.NONE, Border.THIN));
        sheet.row().skip(3).cell("Copia:", Styles.BOLD.end()).cell("Emisor", Styles.TEXT);
        return sheet;
    }
}
