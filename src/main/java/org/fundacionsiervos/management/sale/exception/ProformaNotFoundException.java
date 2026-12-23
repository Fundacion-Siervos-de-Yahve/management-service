package org.fundacionsiervos.management.sale.exception;

public class ProformaNotFoundException extends RuntimeException {
    public ProformaNotFoundException(Long id) {
        super("La proforma con id " + id + " no fue encontrada");
    }
}
