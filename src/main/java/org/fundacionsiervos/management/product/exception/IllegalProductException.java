package org.fundacionsiervos.management.product.exception;

import java.math.BigDecimal;

public class IllegalProductException extends RuntimeException {
    public IllegalProductException(BigDecimal salePrice, BigDecimal costPrice, Long id) {
        super(String.format("El precio de venta ($%s) no puede ser menor al costo ($%s) para el producto con id %s", salePrice, costPrice, id));
    }

    public IllegalProductException(BigDecimal salePrice, BigDecimal costPrice) {
        super(String.format("El precio de venta ($%s) no puede ser menor al costo ($%s)", salePrice, costPrice));
    }
}
