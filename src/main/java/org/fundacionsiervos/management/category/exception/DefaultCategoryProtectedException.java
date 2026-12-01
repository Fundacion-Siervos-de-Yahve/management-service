package org.fundacionsiervos.management.category.exception;

public class DefaultCategoryProtectedException extends RuntimeException {
    public DefaultCategoryProtectedException() {
        super("La categoría 'Varios' es la categoría por defecto y no se puede modificar");
    }
}
