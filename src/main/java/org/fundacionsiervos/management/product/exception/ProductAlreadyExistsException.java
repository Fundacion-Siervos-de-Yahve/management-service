package org.fundacionsiervos.management.product.exception;

public class ProductAlreadyExistsException extends RuntimeException {
    public ProductAlreadyExistsException(String code) {
        super("El producto con código: " + code + " ya existe");
    }
}
