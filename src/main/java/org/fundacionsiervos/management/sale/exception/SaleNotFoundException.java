package org.fundacionsiervos.management.sale.exception;

public class SaleNotFoundException extends RuntimeException {
    public SaleNotFoundException(String message) {
        super(message);
    }

    public SaleNotFoundException(Long id) {
        super("La nota de venta con id " + id + " no fue encontrada");
    }
}
