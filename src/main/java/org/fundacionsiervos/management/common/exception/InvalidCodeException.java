package org.fundacionsiervos.management.common.exception;

/** A code sent by the client does not have a valid format (mapped to HTTP 400). */
public class InvalidCodeException extends IllegalArgumentException {
    public InvalidCodeException(String message) {
        super(message);
    }

    public InvalidCodeException(String message, Throwable cause) {
        super(message, cause);
    }
}
