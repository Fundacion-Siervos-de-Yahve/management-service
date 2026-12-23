package org.fundacionsiervos.management.sale.entity;

public enum SaleType {
    /** Paid in full when it is made. */
    CASH,
    /** The goods leave now and are paid later, before the due date. */
    CREDIT,
    /** Frozen price paid in parts; the goods are reserved and leave when it is paid in full. */
    PLAN
}
