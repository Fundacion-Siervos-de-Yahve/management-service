package org.fundacionsiervos.management.document.service;

import org.fundacionsiervos.management.common.code.ProductCodes;
import org.fundacionsiervos.management.document.engine.CellStyle;
import org.fundacionsiervos.management.document.engine.CellStyle.Border;

/** Cell looks shared by the documents. */
final class Styles {
    static final CellStyle TEXT = CellStyle.PLAIN;
    static final CellStyle BOLD = TEXT.asBold();
    static final CellStyle LABEL = TEXT.size(10);
    static final CellStyle HEADER = BOLD.size(8).center().boxed();
    static final CellStyle BOXED = TEXT.size(10).boxed();
    static final CellStyle BOXED_CENTER = BOXED.center();
    static final CellStyle CODE = BOXED.end();
    static final CellStyle MONEY = BOXED.format(CellStyle.Format.DECIMAL);
    static final CellStyle TOTAL = BOLD.size(11).boxed().format(CellStyle.Format.MONEY);
    static final CellStyle TOTAL_LABEL = BOLD.boxed().center();
    static final CellStyle LEFT_EDGE = TEXT.borders(Border.NONE, Border.NONE, Border.THIN, Border.NONE);
    static final CellStyle RIGHT_EDGE = TEXT.borders(Border.NONE, Border.NONE, Border.NONE, Border.THIN);

    private Styles() {}

    /** The paper documents write the code without its leading zeros: 010121 is shown as 10121. */
    static String shortCode(String fullCode) {
        return fullCode == null ? "" : fullCode.replaceFirst("^0+", "");
    }

    static String shortCode(String supplierCode, String categoryCode, String productCode) {
        return shortCode(ProductCodes.fullCode(supplierCode, categoryCode, productCode));
    }
}
