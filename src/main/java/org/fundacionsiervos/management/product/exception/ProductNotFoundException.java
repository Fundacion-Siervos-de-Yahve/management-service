package org.fundacionsiervos.management.product.exception;

public class ProductNotFoundException extends RuntimeException {
    public ProductNotFoundException(Long id) {
        super("El producto con id " + id + " no fue encontrado");
    }
}
