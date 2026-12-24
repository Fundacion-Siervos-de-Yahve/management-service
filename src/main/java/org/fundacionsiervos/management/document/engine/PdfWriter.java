package org.fundacionsiervos.management.document.engine;

import com.openhtmltopdf.outputdevice.helper.BaseRendererBuilder.FontStyle;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

/** Draws the same sheets as an A4 PDF. Everything is scaled down together when a sheet is wider than the page. */
@Component
public class PdfWriter {
    private static final float POINTS_PER_CHARACTER = 5.6f;
    private static final float A4_WIDTH = 595f;
    private static final float A4_HEIGHT = 842f;
    private static final float MARGIN = 24f;
    /** Space for the outer borders, which would be cut off otherwise. */
    private static final float BORDER_ROOM = 4f;
    /** Left and right padding of a cell, which a column width does not include. */
    private static final float CELL_PADDING = 2f;
    /** Room for the rounding of row heights, so a one-page sheet never spills over. */
    private static final float HEIGHT_SAFETY = 0.97f;
    private static final int BOLD_WEIGHT = 700;
    private static final int NORMAL_WEIGHT = 400;
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");

    public byte[] write(List<Sheet> sheets) {
        try (ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            PdfRendererBuilder builder = new PdfRendererBuilder();
            font(builder, "LiberationSans-Regular.ttf", "arial", NORMAL_WEIGHT);
            font(builder, "LiberationSans-Bold.ttf", "arial", BOLD_WEIGHT);
            font(builder, "Carlito-Regular.ttf", "calibri", NORMAL_WEIGHT);
            font(builder, "Carlito-Bold.ttf", "calibri", BOLD_WEIGHT);
            builder.withHtmlContent(html(sheets), null);
            builder.toStream(out);
            builder.run();
            return out.toByteArray();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private void font(PdfRendererBuilder builder, String file, String family, int weight) {
        builder.useFont(() -> DocumentResources.open("fonts/" + file), family, weight, FontStyle.NORMAL, true);
    }

    String html(List<Sheet> sheets) {
        StringBuilder body = new StringBuilder();
        StringBuilder css = new StringBuilder("body{margin:0;color:#000}table{border-collapse:collapse;table-layout:fixed;margin:0 auto}"
                + "td{padding:0 " + CELL_PADDING + "pt;white-space:nowrap;vertical-align:middle}img{position:absolute}");
        String logo = Base64.getEncoder().encodeToString(DocumentResources.logo());
        for (int i = 0; i < sheets.size(); i++) {
            Sheet sheet = sheets.get(i);
            float width = sheet.isLandscape() ? A4_HEIGHT : A4_WIDTH;
            float height = sheet.isLandscape() ? A4_WIDTH : A4_HEIGHT;
            css.append("@page p").append(i).append("{size:").append(width).append("pt ").append(height)
                    .append("pt;margin:").append(MARGIN).append("pt}.p").append(i).append("{page:p").append(i).append('}');
            body.append("<div class=\"p").append(i).append("\">");
            table(body, sheet, scale(sheet, width - 2 * MARGIN, height - 2 * MARGIN), width - 2 * MARGIN, logo);
            body.append("</div>");
        }
        return "<html><head><style>" + css + "</style></head><body>" + body + "</body></html>";
    }

    private float scale(Sheet sheet, float availableWidth, float availableHeight) {
        float natural = 0;
        for (double w : sheet.widths()) {
            natural += (float) w * POINTS_PER_CHARACTER;
        }
        float scale = Math.min(1f, (availableWidth - BORDER_ROOM) / natural);
        if (sheet.isOnePage()) {
            float total = 0;
            for (Sheet.Row row : sheet.rows()) {
                total += row.height();
            }
            scale = Math.min(scale, availableHeight * HEIGHT_SAFETY / total);
        }
        return scale;
    }

    private void table(StringBuilder out, Sheet sheet, float scale, float availableWidth, String logo) {
        double[] widths = sheet.widths();
        float[] points = new float[widths.length];
        float total = 0;
        for (int i = 0; i < widths.length; i++) {
            points[i] = (float) widths[i] * POINTS_PER_CHARACTER * scale;
            total += points[i];
        }
        float left = (availableWidth - total) / 2;
        out.append("<table style=\"width:").append(total).append("pt\">");
        for (float p : points) {
            out.append("<col style=\"width:").append(p - 2 * CELL_PADDING).append("pt\"/>");
        }
        int index = 0;
        for (Sheet.Row row : sheet.rows()) {
            float height = row.height() * scale;
            out.append("<tr style=\"height:").append(height).append("pt\">");
            int column = 0;
            int cellNumber = 0;
            String pictures = pictures(sheet, index, points, left, scale, logo);
            while (column < widths.length) {
                Sheet.Cell cell = cellNumber < row.cells().size() ? row.cells().get(cellNumber) : null;
                if (cell != null && cell.column() == column) {
                    out.append("<td colspan=\"").append(cell.span()).append("\" style=\"height:").append(height)
                            .append("pt;").append(css(cell.style(), scale)).append("\">").append(pictures)
                            .append(escape(text(cell))).append("</td>");
                    column += cell.span();
                    cellNumber++;
                } else {
                    out.append("<td style=\"height:").append(height).append("pt\">").append(pictures).append("</td>");
                    column++;
                }
                pictures = "";
            }
            out.append("</tr>");
            index++;
        }
        out.append("</table>");
    }

    /** Pictures hang from the first cell of their row. */
    private String pictures(Sheet sheet, int row, float[] points, float left, float scale, String logo) {
        StringBuilder out = new StringBuilder();
        for (Sheet.Picture p : sheet.pictures()) {
            if (p.row() == row) {
                float x = left;
                for (int i = 0; i < p.column(); i++) {
                    x += points[i];
                }
                out.append("<img src=\"data:image/png;base64,").append(logo).append("\" style=\"left:").append(x)
                        .append("pt;width:").append(p.width() * scale).append("pt;height:").append(p.height() * scale)
                        .append("pt\"/>");
            }
        }
        return out.toString();
    }

    private String css(CellStyle style, float scale) {
        StringBuilder css = new StringBuilder("font-family:").append(style.font() == CellStyle.Font.ARIAL ? "arial" : "calibri")
                .append(";font-size:").append(style.size() * scale).append("pt;font-weight:")
                .append(style.bold() ? BOLD_WEIGHT : NORMAL_WEIGHT)
                .append(";text-align:").append(style.align().name().toLowerCase(Locale.ROOT)).append(';');
        border(css, "top", style.top());
        border(css, "bottom", style.bottom());
        border(css, "left", style.left());
        border(css, "right", style.right());
        if (style.fill() != CellStyle.Fill.NONE) {
            css.append("background-color:#").append(style.fill().rgb()).append(';');
        }
        if (style.wrap()) {
            css.append("white-space:normal;");
        }
        if (style.red()) {
            css.append("color:#FF0000;");
        }
        return css.toString();
    }

    private void border(StringBuilder css, String side, CellStyle.Border border) {
        if (border != CellStyle.Border.NONE) {
            css.append("border-").append(side).append(':').append(border == CellStyle.Border.THIN ? "0.6pt" : "1.6pt")
                    .append(" solid #000;");
        }
    }

    static String text(Sheet.Cell cell) {
        Object value = cell.value();
        if (value == null) {
            return "";
        }
        if (value instanceof LocalDate date) {
            return date.format(DATE);
        }
        if (value instanceof Number number) {
            DecimalFormatSymbols symbols = DecimalFormatSymbols.getInstance(Locale.US);
            return switch (cell.style().format()) {
                case MONEY -> new DecimalFormat("$#,##0.00", symbols).format(number);
                case DECIMAL -> new DecimalFormat("#,##0.00", symbols).format(number);
                default -> number.toString();
            };
        }
        return value.toString();
    }

    private static String escape(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;").replace("\"", "&quot;");
    }
}
