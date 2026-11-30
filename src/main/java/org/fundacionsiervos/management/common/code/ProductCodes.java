package org.fundacionsiervos.management.common.code;

import static org.fundacionsiervos.management.common.GlobalConstants.SUPPLIER_CODE_PREFIX;

/** Builds the full article code: supplier number (without "PR") + category code + article number. */
public final class ProductCodes {
    private ProductCodes() {}

    public static String fullCode(String supplierCode, String categoryCode, String productCode) {
        String supplierNumber = supplierCode.startsWith(SUPPLIER_CODE_PREFIX)
                ? supplierCode.substring(SUPPLIER_CODE_PREFIX.length())
                : supplierCode;
        return supplierNumber + categoryCode + productCode;
    }
}
