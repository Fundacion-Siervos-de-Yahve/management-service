package org.fundacionsiervos.management.document.service;

import org.fundacionsiervos.management.document.engine.CellStyle;
import org.fundacionsiervos.management.document.engine.CellStyle.Border;
import org.fundacionsiervos.management.document.engine.Sheet;
import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.supplier.entity.Supplier;

import java.math.BigDecimal;
import java.util.List;

/** "Ingreso de mercadería" (IMC) and "Egreso de mercadería" (EMC), with the issuer's copy below. */
final class MovementDocument {
    private static final double[] WIDTHS = {14, 46.4, 11, 12, 13.7};
    private static final int MINIMUM_LINES = 8;
    private static final float LINE_HEIGHT = 15f;
    private static final float GAP = 24f;

    private MovementDocument() {}

    static Sheet build(List<InventoryMovement> movements) {
        InventoryMovement first = movements.getFirst();
        Sheet sheet = new Sheet(first.getDocumentCode(), WIDTHS).onOnePage();
        copy(sheet, movements);
        sheet.gap(GAP);
        copy(sheet, movements);
        return sheet;
    }

    private static void copy(Sheet sheet, List<InventoryMovement> movements) {
        InventoryMovement first = movements.getFirst();
        Supplier supplier = first.getProduct().getSupplier();
        String title = first.getDirection() == MovementDirection.IN ? "INGRESO DE MERCADERIA" : "EGRESO DE MERCADERIA";
        Letterhead.write(sheet, 1, 1, title, null);
        sheet.gap(14);
        sheet.row().cell("Fecha", Styles.LABEL).cell(first.getMovementDate(), Styles.LABEL)
                .cell("No.", Styles.LABEL).cell(first.getDocumentCode(), 2, Styles.BOLD.size(11));
        sheet.row().cell("Proveedor", Styles.LABEL).cell(supplier.getName(), Styles.LABEL)
                .cell("Código", Styles.LABEL).cell(supplierNumber(supplier), Styles.LABEL);
        sheet.row().cell("Dirección:", Styles.LABEL).cell(supplier.getAddress(), Styles.LABEL)
                .cell("Teléfono:", Styles.LABEL).cell(supplier.getPhone(), 2, Styles.BOXED);
        sheet.row().cell("CÓDIGO", Styles.HEADER).cell("DESCRIPCIÓN", Styles.HEADER).cell("CANTIDAD", Styles.HEADER)
                .cell("P.UNITARIO", Styles.HEADER).cell("TOTAL", Styles.HEADER);
        BigDecimal total = BigDecimal.ZERO;
        for (InventoryMovement movement : movements) {
            var product = movement.getProduct();
            BigDecimal unit = movement.getUnitCost() != null ? movement.getUnitCost() : product.getCurrentCostPrice();
            BigDecimal value = unit.multiply(BigDecimal.valueOf(movement.getQuantity()));
            total = total.add(value);
            String name = product.getVariant() == null ? product.getName() : product.getName() + " (" + product.getVariant() + ")";
            sheet.row(LINE_HEIGHT)
                    .cell(Styles.shortCode(product.getSupplier().getCode(), product.getCategory().getCode(), product.getCode()), Styles.CODE)
                    .cell(name, Styles.BOXED).cell(movement.getQuantity(), Styles.BOXED_CENTER)
                    .cell(unit, Styles.MONEY).cell(value, Styles.MONEY);
        }
        for (int i = movements.size(); i < MINIMUM_LINES; i++) {
            sheet.row(LINE_HEIGHT).cell("", Styles.BOXED).cell("", Styles.BOXED).cell("", Styles.BOXED)
                    .cell("", Styles.BOXED).cell("", Styles.BOXED);
        }
        sheet.row(LINE_HEIGHT).cell("", Styles.BOXED).cell("", Styles.BOXED).cell("", Styles.BOXED)
                .cell("VALOR TOTAL", Styles.TOTAL_LABEL).cell(total, Styles.MONEY);
        sheet.row(30).cell("Observaciones:", Styles.BOLD.size(10).borders(Border.NONE, Border.NONE, Border.THIN, Border.NONE))
                .cell(first.getReference(), 3, Styles.TEXT.size(10).wrapped()).cell("", Styles.RIGHT_EDGE);
        CellStyle signature = Styles.TEXT.size(8).borders(Border.NONE, Border.THIN, Border.NONE, Border.NONE);
        sheet.row(30).cell("", signature.borders(Border.NONE, Border.THIN, Border.THIN, Border.NONE))
                .cell("ENTREGUE CONFORME", signature).cell("", signature).cell("RECIBI CONFORME", 2, signature.borders(Border.NONE, Border.THIN, Border.NONE, Border.THIN));
        sheet.row().skip(3).cell("Copia:", Styles.BOLD.end()).cell("Emisor", Styles.TEXT);
    }

    /** The paper shows the number of the supplier: PR05 is 5. */
    private static String supplierNumber(Supplier supplier) {
        return supplier.getCode().replaceFirst("^\\D*0*", "");
    }
}
