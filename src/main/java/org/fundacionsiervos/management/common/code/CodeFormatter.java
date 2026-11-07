package org.fundacionsiervos.management.common.code;

public interface CodeFormatter {

    String format(int code);

    int extractNumericPart(String code);
}
