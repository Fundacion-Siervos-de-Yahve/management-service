package org.fundacionsiervos.management.sale.exception;

/** An operation that the state of the sale or the stock does not allow (HTTP 409). */
public class SaleRuleException extends RuntimeException {
    public SaleRuleException(String message) {
        super(message);
    }
}
