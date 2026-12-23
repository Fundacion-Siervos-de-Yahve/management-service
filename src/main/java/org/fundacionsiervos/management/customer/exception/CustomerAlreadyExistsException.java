package org.fundacionsiervos.management.customer.exception;

public class CustomerAlreadyExistsException extends RuntimeException {
    public CustomerAlreadyExistsException(String nationalId, String name) {
        super("La cédula " + nationalId + " ya está registrada a nombre de " + name);
    }
}
