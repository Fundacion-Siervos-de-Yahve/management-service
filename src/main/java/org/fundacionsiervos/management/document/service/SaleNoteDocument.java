package org.fundacionsiervos.management.document.service;

import org.fundacionsiervos.management.document.engine.CellStyle;
import org.fundacionsiervos.management.document.engine.CellStyle.Border;
import org.fundacionsiervos.management.document.engine.Sheet;
import org.fundacionsiervos.management.sale.entity.*;

import java.math.BigDecimal;
import java.util.List;

/** The sales note as the foundation prints it: the original and, below, the issuer's short copy. */
final class SaleNoteDocument {
    private static final double[] WIDTHS = {13, 52.7, 13.3, 13.9, 14.7};
    private static final int MINIMUM_LINES = 9;
    private static final float LINE_HEIGHT = 17f;
    private static final float GAP = 40f;

    private SaleNoteDocument() {}

    static Sheet build(Sale sale, List<BankAccount> accounts) {
        Sheet sheet = new Sheet("NV " + sale.getNumber(), WIDTHS).onOnePage();
        Letterhead.write(sheet, 1, 2, "NOTA DE VENTA", "N° " + sale.getNumber());
        if (sale.getStatus() == SaleStatus.CANCELLED) {
            sheet.row(20).skip(1).cell("ANULADA", Styles.BOLD.size(16).center().inRed());
        }
        CustomerBlock.write(sheet, sale.getSaleDate(), sale.getCustomer());
        lines(sheet, sale, true);
        payments(sheet, sale, accounts);
        notes(sheet, sale);
        sheet.row(40).cell("", Styles.LEFT_EDGE).skip(3).cell("", Styles.RIGHT_EDGE);
        CellStyle signature = Styles.TEXT.size(8).borders(Border.NONE, Border.THIN, Border.NONE, Border.NONE);
        sheet.row().cell("", signature.borders(Border.NONE, Border.THIN, Border.THIN, Border.NONE))
                .cell("FIRMA AUTORIZADA", signature).cell("", signature).cell("RECIBÍ CONFORME", 2, signature.borders(Border.NONE, Border.THIN, Border.NONE, Border.THIN));
        sheet.row().skip(3).cell("Copia:", Styles.BOLD.end()).cell("Emisor", Styles.TEXT);

        sheet.gap(GAP);
        sheet.row().cell("Fecha:", Styles.LABEL).cell(sale.getSaleDate(), Styles.LABEL);
        sheet.row().cell(sale.getNumber(), Styles.LABEL.align(CellStyle.Align.LEFT))
                .cell(sale.getCustomer().getName(), Styles.LABEL);
        lines(sheet, sale, false);
        notes(sheet, sale);
        return sheet;
    }

    private static void lines(Sheet sheet, Sale sale, boolean codeTitle) {
        sheet.row().cell(codeTitle ? "CÓDIGO" : "", Styles.HEADER).cell("DESCRIPCIÓN", Styles.HEADER)
                .cell("CANTIDAD", Styles.HEADER).cell("P. UNITARIO", Styles.HEADER).cell("TOTAL", Styles.HEADER);
        for (SaleLine line : sale.getLines()) {
            String name = line.getVariant() == null ? line.getName() : line.getName() + " (" + line.getVariant() + ")";
            sheet.row(LINE_HEIGHT).cell(Styles.shortCode(line.getFullCode()), Styles.CODE).cell(name, Styles.BOXED)
                    .cell(line.getQuantity(), Styles.BOXED_CENTER).cell(line.getUnitPrice(), Styles.MONEY)
                    .cell(line.getTotal(), Styles.MONEY);
        }
        for (int i = sale.getLines().size(); i < MINIMUM_LINES; i++) {
            sheet.row(LINE_HEIGHT).cell("", Styles.BOXED).cell("", Styles.BOXED).cell("", Styles.BOXED)
                    .cell("", Styles.BOXED).cell("", Styles.BOXED);
        }
        sheet.row(LINE_HEIGHT).cell("", Styles.BOXED).cell("", Styles.BOXED).cell("", Styles.BOXED)
                .cell("VALOR TOTAL", Styles.TOTAL_LABEL).cell(sale.getTotal(), Styles.TOTAL);
    }

    private static void payments(Sheet sheet, Sale sale, List<BankAccount> accounts) {
        payment(sheet, "Efectivo", "", paid(sale, null));
        for (BankAccount account : accounts) {
            payment(sheet, "", AccountText.describe(account), paid(sale, account));
        }
        if (sale.getTransport().signum() != 0) {
            payment(sheet, "Transporte", "", sale.getTransport());
        }
        if (sale.getDonation().signum() != 0) {
            payment(sheet, "Donación", "", sale.getDonation());
        }
        payment(sheet, "Otros", "", sale.getOther());
        payment(sheet, "Crédito", "", sale.getStatus() == SaleStatus.CANCELLED ? BigDecimal.ZERO : sale.getBalance());
    }

    private static void payment(Sheet sheet, String label, String detail, BigDecimal amount) {
        CellStyle value = Styles.TEXT.borders(Border.NONE, Border.THIN, Border.NONE, Border.THIN).format(CellStyle.Format.DECIMAL);
        sheet.row().cell(label, Styles.LEFT_EDGE).cell(detail, Styles.TEXT).skip(2)
                .cell(amount.signum() == 0 ? "" : amount, value);
    }

    /** Money received in cash (no account) or in one account. */
    private static BigDecimal paid(Sale sale, BankAccount account) {
        return sale.getPayments().stream()
                .filter(p -> account == null ? p.getMethod() == PaymentMethod.CASH
                        : p.getBankAccount() != null && p.getBankAccount().getId().equals(account.getId()))
                .map(SalePayment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static void notes(Sheet sheet, Sale sale) {
        sheet.row(20).cell("Observaciones:", Styles.LEFT_EDGE)
                .cell(sale.getNotes(), 3, Styles.TEXT.size(10).borders(Border.NONE, Border.THIN, Border.NONE, Border.NONE))
                .cell("", Styles.RIGHT_EDGE);
    }
}
