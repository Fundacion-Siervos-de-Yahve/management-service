package org.fundacionsiervos.management.product.exception;

public class ProductNameAlreadyExistsException extends RuntimeException {
    public ProductNameAlreadyExistsException(String name) {
        super("Este proveedor ya tiene un artículo llamado '" + name
                + "'. Si es otro color o tamaño, agréguelo como variante");
    }
}
