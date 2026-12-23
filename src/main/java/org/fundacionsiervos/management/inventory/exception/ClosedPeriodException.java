package org.fundacionsiervos.management.inventory.exception;

/** A closing rule was broken: a movement dated in a closed month, or a month that cannot be closed. */
public class ClosedPeriodException extends RuntimeException {
    public ClosedPeriodException(String message) {
        super(message);
    }
}
