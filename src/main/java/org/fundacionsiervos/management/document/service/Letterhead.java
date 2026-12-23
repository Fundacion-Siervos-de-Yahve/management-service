package org.fundacionsiervos.management.document.service;

import org.fundacionsiervos.management.document.engine.CellStyle;
import org.fundacionsiervos.management.document.engine.CellStyle.Border;
import org.fundacionsiervos.management.document.engine.Sheet;

/** The foundation's heading: logo on the left, its data in the middle and the document title on the right. */
final class Letterhead {
    static final String ORGANIZATION = "CENTRO NEOCATECUMENAL - GUAYAQUIL";
    static final String PARISH = "Parroquia Santo Tomás de Aquino";
    static final String STREET = "Cooperativa Francisco Jácome MZ. 266 Solar 3";
    static final String PHONE = "Teléfono: 04-2254366 - 0981474239 cncgye@cncecuador.org";
    static final String CITY = "Guayaquil - Ecuador";
    private static final float LOGO_WIDTH = 70f;
    private static final float LOGO_HEIGHT = 67f;
    private static final float LINE = 13.5f;

    private Letterhead() {}

    /**
     * Five centred lines over {@code span} columns starting at {@code from}. {@code title} and {@code number}
     * are written in a box over the remaining columns (none when the title is null).
     */
    static void write(Sheet sheet, int from, int span, String title, String number) {
        sheet.logo(LOGO_WIDTH, LOGO_HEIGHT);
        CellStyle line = Styles.TEXT.center();
        String[] lines = {ORGANIZATION, PARISH, STREET, PHONE, CITY};
        CellStyle[] styles = {line.asBold().size(11), line.asBold().size(10), line, line, line};
        int rest = sheet.widths().length - from - span;
        CellStyle box = Styles.BOLD.size(12).center();
        for (int i = 0; i < lines.length; i++) {
            var row = sheet.row(LINE).skip(from).cell(lines[i], span, styles[i]);
            if (title == null || rest == 0) {
                continue;
            }
            if (i == 1) {
                row.cell(title, rest, number == null ? box
                        : box.borders(Border.MEDIUM, Border.NONE, Border.MEDIUM, Border.MEDIUM));
            } else if (i == 2 && number != null) {
                row.cell(number, rest, box.borders(Border.NONE, Border.MEDIUM, Border.MEDIUM, Border.MEDIUM));
            }
        }
    }
}
