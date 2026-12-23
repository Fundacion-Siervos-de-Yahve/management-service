package org.fundacionsiervos.management.document.service;

import org.fundacionsiervos.management.customer.entity.Customer;
import org.fundacionsiervos.management.document.engine.Sheet;

import java.time.LocalDate;

/** Date and customer data of notes and proformas, over five columns. */
final class CustomerBlock {
    private static final float LINE = 16f;

    private CustomerBlock() {}

    static void write(Sheet sheet, LocalDate date, Customer customer) {
        sheet.row(LINE).cell("Fecha:", Styles.LABEL).cell(date, Styles.LABEL);
        sheet.row(LINE).cell("Cliente:", Styles.LABEL).cell(customer.getName(), Styles.LABEL)
                .cell("Código", Styles.BOXED).cell(customer.getCode(), Styles.BOXED_CENTER).cell("", Styles.BOXED);
        String phone = customer.getMobile() != null ? customer.getMobile() : customer.getPhone();
        sheet.row(LINE).cell("Dirección:", Styles.LABEL).cell(customer.getAddress(), Styles.LABEL)
                .cell("Teléfono:", Styles.BOXED).cell("", Styles.BOXED).cell(phone, Styles.BOXED);
    }
}
