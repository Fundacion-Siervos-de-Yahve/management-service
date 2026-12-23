package org.fundacionsiervos.management.customer.dto;

import org.fundacionsiervos.management.customer.entity.Customer;

public record CustomerResponseDTO(Long id, int code, String name, String nationalId, String address, String phone,
                                  String mobile, String email) {
    public static CustomerResponseDTO from(Customer c) {
        return new CustomerResponseDTO(c.getId(), c.getCode(), c.getName(), c.getNationalId(), c.getAddress(),
                c.getPhone(), c.getMobile(), c.getEmail());
    }
}
