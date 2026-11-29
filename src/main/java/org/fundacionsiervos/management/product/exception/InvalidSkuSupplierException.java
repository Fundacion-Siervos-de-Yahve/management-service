package org.fundacionsiervos.management.product.exception;

public class InvalidSkuSupplierException extends RuntimeException {
    public InvalidSkuSupplierException() {
        super("Uno o más SKUs no existen o no pertenecen al proveedor y código de producto indicados");
    }
}
