package org.fundacionsiervos.management.document.engine;

/** Look of one cell. Instances are immutable: every method returns a changed copy. */
public record CellStyle(Font font, int size, boolean bold, Align align, Border top, Border bottom, Border left,
                        Border right, Fill fill, Format format, boolean wrap, boolean red) {
    public enum Font { ARIAL, CALIBRI }
    public enum Align { LEFT, CENTER, RIGHT }
    public enum Border { NONE, THIN, MEDIUM }
    public enum Format { TEXT, INTEGER, DECIMAL, MONEY, DATE }
    public enum Fill {
        NONE(null), YELLOW("FFFF00"), ORANGE("FFC000"), GREEN("E2EFDA"), BLUE("3366FF");

        private final String rgb;

        Fill(String rgb) {
            this.rgb = rgb;
        }

        public String rgb() {
            return rgb;
        }
    }

    public static final CellStyle PLAIN = new CellStyle(Font.ARIAL, 9, false, Align.LEFT, Border.NONE, Border.NONE,
            Border.NONE, Border.NONE, Fill.NONE, Format.TEXT, false, false);

    public CellStyle font(Font value) {
        return new CellStyle(value, size, bold, align, top, bottom, left, right, fill, format, wrap, red);
    }

    public CellStyle size(int value) {
        return new CellStyle(font, value, bold, align, top, bottom, left, right, fill, format, wrap, red);
    }

    public CellStyle asBold() {
        return new CellStyle(font, size, true, align, top, bottom, left, right, fill, format, wrap, red);
    }

    public CellStyle align(Align value) {
        return new CellStyle(font, size, bold, value, top, bottom, left, right, fill, format, wrap, red);
    }

    public CellStyle center() {
        return align(Align.CENTER);
    }

    public CellStyle end() {
        return align(Align.RIGHT);
    }

    public CellStyle borders(Border t, Border b, Border l, Border r) {
        return new CellStyle(font, size, bold, align, t, b, l, r, fill, format, wrap, red);
    }

    public CellStyle boxed() {
        return borders(Border.THIN, Border.THIN, Border.THIN, Border.THIN);
    }

    public CellStyle fill(Fill value) {
        return new CellStyle(font, size, bold, align, top, bottom, left, right, value, format, wrap, red);
    }

    public CellStyle format(Format value) {
        return new CellStyle(font, size, bold, value == Format.TEXT ? align : Align.RIGHT, top, bottom, left, right, fill,
                value, wrap, red);
    }

    /** Same look, showing its value as a date. */
    public CellStyle dated() {
        return new CellStyle(font, size, bold, align, top, bottom, left, right, fill, Format.DATE, wrap, red);
    }

    public CellStyle wrapped() {
        return new CellStyle(font, size, bold, align, top, bottom, left, right, fill, format, true, red);
    }

    public CellStyle inRed() {
        return new CellStyle(font, size, bold, align, top, bottom, left, right, fill, format, wrap, true);
    }
}
