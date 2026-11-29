package org.fundacionsiervos.management.product.exception;

public class ProductNotFoundException extends RuntimeException {
    public ProductNotFoundException(Long id) {
        super("El producto con id " + id + " no fue encontrado");
    }

    public ProductNotFoundException(String code) {
        super("El producto con código " + code + " no fue encontrado");
    }
}
