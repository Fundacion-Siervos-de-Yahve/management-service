package org.fundacionsiervos.management.document.engine;

import java.util.ArrayList;
import java.util.List;

/**
 * One printable page, described once and written both as Excel and as PDF, so the two always match.
 * Column widths use the Excel unit (characters), copied from the foundation's own files.
 */
public class Sheet {
    public record Cell(int column, int span, Object value, CellStyle style) {}

    public record Row(float height, List<Cell> cells) {}

    /** A picture placed over the cells, with its top left corner at the given row. Size in points. */
    public record Picture(int row, int column, float width, float height) {}

    private static final float DEFAULT_ROW_HEIGHT = 15f;

    private final String name;
    private final double[] widths;
    private final List<Row> rows = new ArrayList<>();
    private final List<Picture> pictures = new ArrayList<>();
    private boolean landscape;
    private boolean onePage;

    public Sheet(String name, double... widths) {
        this.name = name;
        this.widths = widths;
    }

    public Sheet landscape() {
        this.landscape = true;
        return this;
    }

    public Sheet onOnePage() {
        this.onePage = true;
        return this;
    }

    public RowBuilder row() {
        return row(DEFAULT_ROW_HEIGHT);
    }

    public RowBuilder row(float height) {
        List<Cell> cells = new ArrayList<>();
        rows.add(new Row(height, cells));
        return new RowBuilder(cells);
    }

    public void gap(float height) {
        row(height);
    }

    public void logo(float width, float height) {
        pictures.add(new Picture(rows.size(), 0, width, height));
    }

    /** Adds cells from left to right. */
    public class RowBuilder {
        private final List<Cell> cells;
        private int column;

        private RowBuilder(List<Cell> cells) {
            this.cells = cells;
        }

        public RowBuilder cell(Object value, CellStyle style) {
            return cell(value, 1, style);
        }

        public RowBuilder cell(Object value, int span, CellStyle style) {
            if (column + span > widths.length) {
                throw new IllegalStateException("Too many cells in a row of " + name);
            }
            cells.add(new Cell(column, span, value, style));
            column += span;
            return this;
        }

        public RowBuilder skip(int count) {
            column += count;
            return this;
        }
    }

    public String name() {
        return name;
    }

    public double[] widths() {
        return widths.clone();
    }

    public List<Row> rows() {
        return rows;
    }

    public List<Picture> pictures() {
        return pictures;
    }

    public boolean isLandscape() {
        return landscape;
    }

    public boolean isOnePage() {
        return onePage;
    }
}
