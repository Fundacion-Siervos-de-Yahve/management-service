package org.fundacionsiervos.management.document.service;

import org.fundacionsiervos.management.document.engine.CellStyle;
import org.fundacionsiervos.management.document.engine.CellStyle.Border;
import org.fundacionsiervos.management.document.engine.CellStyle.Format;
import org.fundacionsiervos.management.document.engine.Sheet;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.sale.entity.*;

import java.math.BigDecimal;
import java.util.*;
import java.util.function.Function;

/**
 * The monthly sales sheets, one per modality, plus one with the totals of every note. What belongs to a whole
 * note (accounts, credit, transport...) is written once, on its first line in the first sheet where it appears,
 * so nothing is counted twice.
 */
final class SalesReportDocument {
    private static final float LINE_HEIGHT = 17f;
    private static final CellStyle HEADER = Styles.BOLD.size(9).center().boxed().fill(CellStyle.Fill.YELLOW).wrapped();
    private static final CellStyle CELL = Styles.TEXT.boxed();
    private static final CellStyle MONEY = CELL.format(Format.DECIMAL);
    private static final CellStyle SUM = Styles.BOLD.boxed().format(Format.DECIMAL);

    /** Totals of a note, in the order of the columns. */
    private record NoteValues(List<BigDecimal> accounts, BigDecimal cash, BigDecimal credit, BigDecimal transport,
                              BigDecimal donation, BigDecimal other) {}

    private enum Kind {
        QUITO(AcquisitionType.QUITO, "Quito venta",
                "TIENDA CNC - QUITO  VENTA DE MERCADERÍA EN CONSIGNACIÓN", false),
        CONSIGNMENT(AcquisitionType.GYE_CONSIGNACION, "Gquil-venta consig",
                "TIENDA CNC - GUAYAQUIL  VENTA DE MERCADERÍA EN CONSIGNACIÓN", true),
        BOUGHT(AcquisitionType.GYE_COMPRADA, "Gquil-venta comprada",
                "TIENDA CNC - GUAYAQUIL  VENTA DE MERCADERÍA COMPRADA", true),
        SERVICES(null, "Servicios", "TIENDA CNC - GUAYAQUIL  SERVICIOS", false);

        private final AcquisitionType type;
        private final String sheet;
        private final String title;
        private final boolean withCost;

        Kind(AcquisitionType type, String sheet, String title, boolean withCost) {
            this.type = type;
            this.sheet = sheet;
            this.title = title;
            this.withCost = withCost;
        }
    }

    private SalesReportDocument() {}

    static List<Sheet> build(List<SaleLine> lines, List<BankAccount> accounts, String author) {
        List<SaleLine> sold = lines.stream().filter(l -> l.getQuantity() > l.getReturnedQuantity()).toList();
        Set<Long> counted = new HashSet<>();
        List<Sheet> sheets = new ArrayList<>();
        for (Kind kind : Kind.values()) {
            List<SaleLine> own = sold.stream().filter(l -> l.getAcquisitionType() == kind.type).toList();
            if (kind != Kind.SERVICES || !own.isEmpty()) {
                sheets.add(sheet(kind, own, accounts, counted, author));
            }
        }
        sheets.add(summary(sold, accounts));
        return sheets;
    }

    private static Sheet sheet(Kind kind, List<SaleLine> lines, List<BankAccount> accounts, Set<Long> counted,
                               String author) {
        List<String> titles = new ArrayList<>(List.of("NOTA DE VENTA", "FECHA", "CÓDIGO", "CLIENTE", "CÓDIGO",
                "DESCRIPCIÓN", "CANTIDAD"));
        List<Double> widths = new ArrayList<>(List.of(9.3, 11.0, 7.6, 25.0, 8.7, 31.3, 9.0));
        if (kind.withCost) {
            add(titles, widths, 10.0, "C.UNITARIO", "P.UNITARIO", "TOTAL COSTO", "TOTAL VENTA", "UTILIDAD EN VENTA");
        } else {
            add(titles, widths, 10.0, "P.UNITARIO", "TOTAL VENTA");
        }
        accounts.forEach(a -> add(titles, widths, 11.7, a.getNumber()));
        add(titles, widths, 12.5, "1103", "TRANSPORTE", "DONACION", "OTROS");

        Sheet sheet = new Sheet(kind.sheet, widths.stream().mapToDouble(Double::doubleValue).toArray()).landscape();
        int span = widths.size();
        Letterhead.write(sheet, 3, 4, null, null);
        sheet.row(20).cell(kind.title, span, Styles.BOLD.size(12).center());
        Sheet.RowBuilder header = sheet.row(30);
        titles.forEach(title -> header.cell(title, HEADER));

        BigDecimal[] totals = new BigDecimal[span];
        BigDecimal cash = BigDecimal.ZERO;
        for (SaleLine line : lines) {
            Sale sale = line.getSale();
            int quantity = line.getQuantity() - line.getReturnedQuantity();
            BigDecimal units = BigDecimal.valueOf(quantity);
            BigDecimal cost = line.getUnitCost() == null ? BigDecimal.ZERO : line.getUnitCost();
            BigDecimal totalSale = line.getUnitPrice().multiply(units);
            Sheet.RowBuilder row = sheet.row(LINE_HEIGHT)
                    .cell(sale.getNumber(), CELL.center()).cell(sale.getDeliveredAt(), CELL.center())
                    .cell(sale.getCustomer().getCode(), CELL.center()).cell(sale.getCustomer().getName(), CELL)
                    .cell(Styles.shortCode(line.getFullCode()), CELL.end()).cell(line.getName(), CELL)
                    .cell(quantity, CELL.center());
            int column = 7;
            List<BigDecimal> money = kind.withCost
                    ? List.of(cost, line.getUnitPrice(), cost.multiply(units), totalSale, totalSale.subtract(cost.multiply(units)))
                    : List.of(line.getUnitPrice(), totalSale);
            int unitColumns = kind.withCost ? 2 : 1;
            for (int i = 0; i < money.size(); i++, column++) {
                row.cell(money.get(i), MONEY);
                if (i >= unitColumns) {
                    totals[column] = plus(totals[column], money.get(i));
                }
            }
            boolean first = counted.add(sale.getId());
            NoteValues note = first ? values(sale, accounts) : null;
            if (first) {
                cash = cash.add(note.cash());
            }
            List<BigDecimal> extras = new ArrayList<>();
            if (first) {
                extras.addAll(note.accounts());
                extras.addAll(List.of(note.credit(), note.transport(), note.donation(), note.other()));
            }
            for (int i = 0; i < accounts.size() + 4; i++, column++) {
                BigDecimal value = first ? extras.get(i) : BigDecimal.ZERO;
                row.cell(value.signum() == 0 ? "" : value, MONEY);
                totals[column] = plus(totals[column], value);
            }
        }
        Sheet.RowBuilder total = sheet.row(LINE_HEIGHT).cell("Total de ventas del mes", 7, Styles.BOLD.boxed().end());
        for (int i = 7; i < span; i++) {
            total.cell(totals[i] == null ? "" : totals[i], SUM);
        }
        footer(sheet, kind, accounts, lines, totals, cash, author);
        return sheet;
    }

    private static void footer(Sheet sheet, Kind kind, List<BankAccount> accounts, List<SaleLine> lines,
                               BigDecimal[] totals, BigDecimal cash, String author) {
        BigDecimal sales = lines.stream()
                .map(l -> l.getUnitPrice().multiply(BigDecimal.valueOf(l.getQuantity() - l.getReturnedQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        int firstAccount = totals.length - accounts.size() - 4;
        BigDecimal transfers = BigDecimal.ZERO;
        for (int i = firstAccount; i < firstAccount + accounts.size(); i++) {
            transfers = plus(totals[i], transfers);
        }
        BigDecimal credit = plus(totals[firstAccount + accounts.size()], BigDecimal.ZERO);
        sheet.gap(14);
        CellStyle amount = Styles.TEXT.format(Format.DECIMAL);
        if (kind == Kind.QUITO) {
            line(sheet, "Total de ventas del mes", sales, amount);
            line(sheet, "Ventas en efectivo", cash, amount);
            line(sheet, "Depositos/transferencias de Guayaquil (110201)", transfers, amount);
            line(sheet, "Depositos y transferencias de Quito", null, amount);
            line(sheet, "Crédito", credit, amount);
            return;
        }
        for (int i = 0; i < accounts.size(); i++) {
            sheet.row().cell(i == 0 ? "NOTAS:" : "", 2, Styles.BOLD).cell(accounts.get(i).getNumber(), 2, Styles.TEXT)
                    .cell("Banco Pichincha", Styles.TEXT);
        }
        sheet.row().skip(2).cell("1103", 2, Styles.TEXT).cell("Ctas.x Cobrar", Styles.TEXT);
        sheet.row().skip(2).cell("2102", 2, Styles.TEXT).cell("Varios Acreedores", Styles.TEXT);
        line(sheet, "Venta en efectivo", cash, amount);
        line(sheet, "Venta a credito", credit, amount);
        line(sheet, "Venta transferencia", transfers, amount);
        sheet.gap(14);
        sheet.row().cell("Elaborado por: " + author, 4, Styles.TEXT);
    }

    private static void line(Sheet sheet, String label, BigDecimal value, CellStyle style) {
        sheet.row().skip(3).cell(label, 3, Styles.BOLD).cell(value == null ? "" : value, style);
    }

    /** One row per note with everything that was paid for it. */
    private static Sheet summary(List<SaleLine> lines, List<BankAccount> accounts) {
        List<String> titles = new ArrayList<>(List.of("NOTA DE VENTA", "FECHA", "CLIENTE", "TOTAL", "EFECTIVO"));
        List<Double> widths = new ArrayList<>(List.of(9.3, 11.0, 30.0, 11.0, 11.0));
        accounts.forEach(a -> add(titles, widths, 11.7, a.getNumber()));
        add(titles, widths, 12.5, "1103 CRÉDITO", "TRANSPORTE", "DONACION", "OTROS");
        Sheet sheet = new Sheet("Resumen por nota", widths.stream().mapToDouble(Double::doubleValue).toArray()).landscape();
        Letterhead.write(sheet, 2, 2, null, null);
        sheet.row(20).cell("RESUMEN POR NOTA DE VENTA", widths.size(), Styles.BOLD.size(12).center());
        Sheet.RowBuilder header = sheet.row(30);
        titles.forEach(title -> header.cell(title, HEADER));

        Map<Long, Sale> sales = new LinkedHashMap<>();
        lines.forEach(l -> sales.put(l.getSale().getId(), l.getSale()));
        BigDecimal[] totals = new BigDecimal[widths.size()];
        for (Sale sale : sales.values()) {
            NoteValues note = values(sale, accounts);
            List<BigDecimal> money = new ArrayList<>(List.of(sale.getTotal(), note.cash()));
            money.addAll(note.accounts());
            money.addAll(List.of(note.credit(), note.transport(), note.donation(), note.other()));
            Sheet.RowBuilder row = sheet.row(LINE_HEIGHT).cell(sale.getNumber(), CELL.center())
                    .cell(sale.getDeliveredAt(), CELL.center()).cell(sale.getCustomer().getName(), CELL);
            for (int i = 0; i < money.size(); i++) {
                row.cell(money.get(i).signum() == 0 ? "" : money.get(i), MONEY);
                totals[i + 3] = plus(totals[i + 3], money.get(i));
            }
        }
        Sheet.RowBuilder total = sheet.row(LINE_HEIGHT).cell("Total", 3, Styles.BOLD.boxed().end());
        for (int i = 3; i < widths.size(); i++) {
            total.cell(totals[i] == null ? "" : totals[i], SUM.borders(Border.THIN, Border.MEDIUM, Border.THIN, Border.THIN));
        }
        return sheet;
    }

    private static NoteValues values(Sale sale, List<BankAccount> accounts) {
        Function<BankAccount, BigDecimal> received = account -> sale.getPayments().stream()
                .filter(p -> account == null ? p.getMethod() == PaymentMethod.CASH
                        : p.getBankAccount() != null && p.getBankAccount().getId().equals(account.getId()))
                .map(SalePayment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        return new NoteValues(accounts.stream().map(received).toList(), received.apply(null), sale.getBalance(),
                sale.getTransport(), sale.getDonation(), sale.getOther());
    }

    private static void add(List<String> titles, List<Double> widths, double width, String... names) {
        for (String name : names) {
            titles.add(name);
            widths.add(width);
        }
    }

    private static BigDecimal plus(BigDecimal current, BigDecimal value) {
        BigDecimal base = current == null ? BigDecimal.ZERO : current;
        return value == null ? base : base.add(value);
    }
}
