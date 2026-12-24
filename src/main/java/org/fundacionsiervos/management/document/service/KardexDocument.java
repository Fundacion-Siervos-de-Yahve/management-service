package org.fundacionsiervos.management.document.service;

import org.fundacionsiervos.management.document.engine.CellStyle;
import org.fundacionsiervos.management.document.engine.CellStyle.Border;
import org.fundacionsiervos.management.document.engine.CellStyle.Format;
import org.fundacionsiervos.management.document.engine.Sheet;
import org.fundacionsiervos.management.inventory.dto.KardexEntryDTO;
import org.fundacionsiervos.management.inventory.dto.KardexResponseDTO;
import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.inventory.entity.MovementReason;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/** The kardex of one article, laid out like the foundation's kardex books. */
final class KardexDocument {
    private static final double[] WIDTHS = {13, 24, 9, 10, 11, 9, 10, 11, 9, 10, 11};
    private static final float LINE_HEIGHT = 15f;
    private static final int MONEY_SCALE = 2;
    private static final CellStyle HEADER = Styles.BOLD.size(10).center().boxed().wrapped();
    private static final CellStyle CELL = Styles.TEXT.boxed();

    private KardexDocument() {}

    static Sheet build(KardexResponseDTO kardex) {
        Sheet sheet = new Sheet("Kardex", WIDTHS).landscape();
        CellStyle title = Styles.BOLD.size(11).center();
        sheet.row().cell(Letterhead.ORGANIZATION, WIDTHS.length, title);
        sheet.row().cell(Letterhead.STREET, WIDTHS.length, title);
        sheet.row().cell(Letterhead.PARISH, WIDTHS.length, title);
        sheet.row().cell(Letterhead.PHONE, WIDTHS.length, title);
        sheet.gap(8);
        sheet.row().cell("KARDEX", WIDTHS.length, title);
        sheet.row().cell("Método PEPS", WIDTHS.length, title);
        String name = kardex.variant() == null ? kardex.name() : kardex.name() + " (" + kardex.variant() + ")";
        sheet.row().cell("Artículo:", Styles.BOLD).cell(name, 4, Styles.TEXT).cell("Cantidad mínima:", 3, Styles.BOLD);
        sheet.row().cell("Código:", Styles.BOLD).cell("PR" + kardex.fullCode(), 4, Styles.TEXT)
                .cell("Cantidad máxima:", 3, Styles.BOLD);
        CellStyle upper = HEADER.borders(Border.MEDIUM, Border.NONE, Border.THIN, Border.THIN);
        CellStyle lower = HEADER.borders(Border.NONE, Border.MEDIUM, Border.THIN, Border.THIN);
        sheet.row(16).cell("", upper).cell("", upper).cell("Entradas", 3, HEADER).cell("Salidas", 3, HEADER)
                .cell("Existencias", 3, HEADER);
        Sheet.RowBuilder header = sheet.row(28).cell("Fecha", lower).cell("Detalle", lower);
        for (int i = 0; i < 3; i++) {
            header.cell("Cantidad", lower).cell("Costo Unitario", lower).cell("Total", lower);
        }
        for (KardexEntryDTO entry : kardex.movements()) {
            boolean in = entry.direction() == MovementDirection.IN;
            Sheet.RowBuilder row = sheet.row(LINE_HEIGHT).cell(entry.movementDate(), CELL.center())
                    .cell(detail(entry), CELL);
            block(row, in, entry);
            block(row, !in, entry);
            row.cell(entry.balance(), CELL.center())
                    .cell(entry.balance() == 0 ? "" : entry.balanceValue()
                            .divide(BigDecimal.valueOf(entry.balance()), MONEY_SCALE, RoundingMode.HALF_UP),
                            CELL.format(Format.DECIMAL))
                    .cell(entry.balanceValue(), CELL.format(Format.DECIMAL));
        }
        return sheet;
    }

    private static void block(Sheet.RowBuilder row, boolean used, KardexEntryDTO entry) {
        row.cell(used ? entry.quantity() : "", CELL.center())
                .cell(used ? entry.effectiveUnitCost() : "", CELL.format(Format.DECIMAL))
                .cell(used ? entry.totalCost() : "", CELL.format(Format.DECIMAL));
    }

    private static String detail(KardexEntryDTO entry) {
        String text = Stream.of(entry.documentCode(), entry.reference())
                .filter(Objects::nonNull)
                .collect(Collectors.joining(" "));
        return text.isBlank() ? label(entry.reason()) : text;
    }

    private static String label(MovementReason reason) {
        return switch (reason) {
            case PURCHASE -> "Compra";
            case QUITO_TRANSFER -> "Traslado desde Quito";
            case CONSIGNMENT -> "Consignación";
            case CUSTOMER_RETURN -> "Devolución de cliente";
            case REPAIRED -> "Artículo reparado";
            case INITIAL_BALANCE -> "Inventario inicial";
            case DONATION -> "Donación";
            case ADJUSTMENT -> "Ajuste";
            case SUPPLIER_RETURN -> "Devolución al proveedor";
            case REPAIR -> "Envío a reparación";
            case SALE -> "Venta";
            case SALE_CANCELLATION -> "Anulación de venta";
        };
    }
}
