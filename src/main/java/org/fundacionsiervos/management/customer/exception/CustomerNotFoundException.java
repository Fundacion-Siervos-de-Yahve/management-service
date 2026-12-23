package org.fundacionsiervos.management.customer.exception;

public class CustomerNotFoundException extends RuntimeException {
    public CustomerNotFoundException(Long id) {
        super("El cliente con id " + id + " no fue encontrado");
    }
}
