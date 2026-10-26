package org.fundacionsiervos.management.supplier.exception;

public class SupplierCodeAlreadyExistsException extends RuntimeException {
    public SupplierCodeAlreadyExistsException(String code) {
        super("Proveedor con codigo: " + code + " ya existe");
    }
}
