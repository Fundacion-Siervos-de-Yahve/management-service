package org.fundacionsiervos.management.document.engine;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.PrintSetup;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.ss.util.RegionUtil;
import org.apache.poi.util.Units;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Component
public class XlsxWriter {
    private static final int WIDTH_UNITS_PER_CHARACTER = 256;
    private static final short FIT_ONE_PAGE_WIDE = 1;
    private static final short AS_MANY_PAGES_AS_NEEDED = 0;

    public byte[] write(List<Sheet> sheets) {
        try (XSSFWorkbook workbook = new XSSFWorkbook(); ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            Map<CellStyle, XSSFCellStyle> styles = new HashMap<>();
            for (Sheet sheet : sheets) {
                write(workbook, sheet, styles);
            }
            workbook.write(out);
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void write(XSSFWorkbook workbook, Sheet sheet, Map<CellStyle, XSSFCellStyle> styles) {
        XSSFSheet target = workbook.createSheet(sheet.name());
        double[] widths = sheet.widths();
        for (int i = 0; i < widths.length; i++) {
            target.setColumnWidth(i, (int) (widths[i] * WIDTH_UNITS_PER_CHARACTER));
        }
        int index = 0;
        for (Sheet.Row row : sheet.rows()) {
            XSSFRow targetRow = target.createRow(index);
            targetRow.setHeightInPoints(row.height());
            for (Sheet.Cell cell : row.cells()) {
                CellStyle look = cell.value() instanceof LocalDate ? cell.style().dated() : cell.style();
                write(targetRow, cell, styles.computeIfAbsent(look, style -> style(workbook, style)));
                if (cell.span() > 1) {
                    merge(target, index, cell);
                }
            }
            index++;
        }
        if (!sheet.pictures().isEmpty()) {
            int picture = workbook.addPicture(DocumentResources.logo(), XSSFWorkbook.PICTURE_TYPE_PNG);
            XSSFDrawing drawing = target.createDrawingPatriarch();
            for (Sheet.Picture p : sheet.pictures()) {
                XSSFClientAnchor anchor = new XSSFClientAnchor(0, 0, Units.toEMU(p.width()), Units.toEMU(p.height()),
                        p.column(), p.row(), p.column(), p.row());
                drawing.createPicture(anchor, picture);
            }
        }
        PrintSetup setup = target.getPrintSetup();
        setup.setPaperSize(PrintSetup.A4_PAPERSIZE);
        setup.setLandscape(sheet.isLandscape());
        setup.setFitWidth(FIT_ONE_PAGE_WIDE);
        setup.setFitHeight(sheet.isOnePage() ? FIT_ONE_PAGE_WIDE : AS_MANY_PAGES_AS_NEEDED);
        target.setFitToPage(true);
        target.setHorizontallyCenter(true);
        target.setDisplayGridlines(false);
    }

    private void write(XSSFRow row, Sheet.Cell cell, XSSFCellStyle style) {
        XSSFCell target = row.createCell(cell.column());
        target.setCellStyle(style);
        switch (cell.value()) {
            case null -> { }
            case Number number -> target.setCellValue(number.doubleValue());
            case LocalDate date -> target.setCellValue(date);
            default -> target.setCellValue(cell.value().toString());
        }
        // The rest of a merged area needs the style too, or its borders are lost.
        for (int i = 1; i < cell.span(); i++) {
            row.createCell(cell.column() + i).setCellStyle(style);
        }
    }

    private void merge(XSSFSheet target, int row, Sheet.Cell cell) {
        CellRangeAddress area = new CellRangeAddress(row, row, cell.column(), cell.column() + cell.span() - 1);
        target.addMergedRegion(area);
        RegionUtil.setBorderTop(border(cell.style().top()), area, target);
        RegionUtil.setBorderBottom(border(cell.style().bottom()), area, target);
        RegionUtil.setBorderLeft(border(cell.style().left()), area, target);
        RegionUtil.setBorderRight(border(cell.style().right()), area, target);
    }

    private XSSFCellStyle style(XSSFWorkbook workbook, CellStyle style) {
        XSSFFont font = workbook.createFont();
        font.setFontName(style.font() == CellStyle.Font.ARIAL ? "Arial" : "Calibri");
        font.setFontHeightInPoints((short) style.size());
        font.setBold(style.bold());
        if (style.red()) {
            font.setColor(new XSSFColor(new byte[]{(byte) 0xFF, 0, 0}, null));
        }
        XSSFCellStyle target = workbook.createCellStyle();
        target.setFont(font);
        target.setAlignment(switch (style.align()) {
            case LEFT -> HorizontalAlignment.LEFT;
            case CENTER -> HorizontalAlignment.CENTER;
            case RIGHT -> HorizontalAlignment.RIGHT;
        });
        target.setVerticalAlignment(VerticalAlignment.CENTER);
        target.setWrapText(style.wrap());
        target.setBorderTop(border(style.top()));
        target.setBorderBottom(border(style.bottom()));
        target.setBorderLeft(border(style.left()));
        target.setBorderRight(border(style.right()));
        if (style.fill() != CellStyle.Fill.NONE) {
            target.setFillForegroundColor(new XSSFColor(java.util.HexFormat.of().parseHex(style.fill().rgb()), null));
            target.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        }
        String format = switch (style.format()) {
            case TEXT -> null;
            case INTEGER -> "0";
            case DECIMAL -> "#,##0.00";
            case MONEY -> "\"$\"#,##0.00";
            case DATE -> "dd/mm/yyyy";
        };
        if (format != null) {
            target.setDataFormat(workbook.createDataFormat().getFormat(format));
        }
        return target;
    }

    private static BorderStyle border(CellStyle.Border border) {
        return switch (border) {
            case NONE -> BorderStyle.NONE;
            case THIN -> BorderStyle.THIN;
            case MEDIUM -> BorderStyle.MEDIUM;
        };
    }
}
