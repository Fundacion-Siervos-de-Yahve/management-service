package org.fundacionsiervos.management.product.exception;

public class InvalidProductIdsException extends RuntimeException {
    public InvalidProductIdsException() {
        super("Uno o más productos no existen o no pertenecen al proveedor y código de producto indicados");
    }
}
