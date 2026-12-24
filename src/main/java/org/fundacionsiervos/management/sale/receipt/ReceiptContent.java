package org.fundacionsiervos.management.sale.receipt;

/** A receipt ready to be stored: the bytes, their real type and the extension that goes with it. */
public record ReceiptContent(byte[] bytes, String type, String extension) {}
