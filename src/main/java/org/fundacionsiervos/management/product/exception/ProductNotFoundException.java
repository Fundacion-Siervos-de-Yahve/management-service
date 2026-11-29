package org.fundacionsiervos.management.product.exception;

public class ProductNotFoundException extends RuntimeException {
    public ProductNotFoundException(Long id) {
        super("El producto con id " + id + " no fue encontrado");
    }

    public ProductNotFoundException(String code, String ids) {
        super("El/Los producto(s) con código " + code + " e id(s) " + ids + " no fueron encontrados");
    }

    public ProductNotFoundException(String code, Long supplierId) {
        super("El producto con código " + code + " no fue encontrado para el proveedor ID " + supplierId);
    }
}
