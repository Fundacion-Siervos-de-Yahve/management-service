package org.fundacionsiervos.management.category.exception;

public class CategoryCodeAlreadyExistsException extends RuntimeException {
    public CategoryCodeAlreadyExistsException(String code) {
        super("Categoría con código: " + code + " ya existe");
    }
}
