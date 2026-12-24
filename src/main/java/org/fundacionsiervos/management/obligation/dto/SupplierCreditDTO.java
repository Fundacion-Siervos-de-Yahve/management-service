package org.fundacionsiervos.management.obligation.dto;

import java.math.BigDecimal;

/** Money a supplier owes back because goods already paid for were returned. */
public record SupplierCreditDTO(Long supplierId, String supplierName, BigDecimal amount) {}
