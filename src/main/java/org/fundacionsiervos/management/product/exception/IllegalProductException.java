package org.fundacionsiervos.management.product.exception;

import java.math.BigDecimal;

public class IllegalProductException extends RuntimeException {
    public IllegalProductException(BigDecimal salePrice, BigDecimal costPrice, String sku) {
        super(String.format("El precio de venta ($%s) no puede ser menor al costo ($%s) para el SKU '%s'", salePrice, costPrice, sku));
    }

    public IllegalProductException(BigDecimal salePrice, BigDecimal costPrice) {
        super(String.format("El precio de venta ($%s) no puede ser menor al costo ($%s)", salePrice, costPrice));
    }
}
