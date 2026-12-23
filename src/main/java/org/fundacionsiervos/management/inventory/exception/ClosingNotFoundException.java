package org.fundacionsiervos.management.inventory.exception;

public class ClosingNotFoundException extends RuntimeException {
    public ClosingNotFoundException(Long id) {
        super("El cierre con id " + id + " no fue encontrado");
    }
}
