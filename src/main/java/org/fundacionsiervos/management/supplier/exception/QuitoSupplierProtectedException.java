package org.fundacionsiervos.management.supplier.exception;

public class QuitoSupplierProtectedException extends RuntimeException {
    public QuitoSupplierProtectedException() {
        super("El proveedor de Quito es fijo y no se puede modificar");
    }
}
