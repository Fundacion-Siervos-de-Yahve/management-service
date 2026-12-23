package org.fundacionsiervos.management.sale.dto;

import org.fundacionsiervos.management.sale.entity.PaymentMethod;

/** How money was given back to the customer. Needed only when there is money to give back. */
public record RefundRequestDTO(PaymentMethod refundMethod, Long bankAccountId) {}
