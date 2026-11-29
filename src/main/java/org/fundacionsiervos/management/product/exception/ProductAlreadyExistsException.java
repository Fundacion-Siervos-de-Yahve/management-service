package org.fundacionsiervos.management.product.exception;

public class ProductAlreadyExistsException extends RuntimeException {
    public ProductAlreadyExistsException(String code) {
        super("El producto con código: " + code + " ya existe");
    }

    public ProductAlreadyExistsException(String variant, String code) {
        super("La variante '" + variant + "' ya existe para el producto con código: " + code);
    }
}
