package org.fundacionsiervos.management.category.exception;

public class CategoryNotFoundException extends RuntimeException {
    public CategoryNotFoundException(Long id) {
        super("Categoría con id " + id + " no encontrado.");
    }
}
