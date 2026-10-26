package org.fundacionsiervos.management.supplier.exception;

public class SupplierNotFoundException extends RuntimeException {
    public SupplierNotFoundException(Long id) {
        super("Proveedor con id " + id + " no encontrado.");
    }
}
