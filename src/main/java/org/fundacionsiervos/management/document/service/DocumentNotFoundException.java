package org.fundacionsiervos.management.document.service;

public class DocumentNotFoundException extends RuntimeException {
    public DocumentNotFoundException(String code) {
        super("No existe el documento " + code);
    }
}
