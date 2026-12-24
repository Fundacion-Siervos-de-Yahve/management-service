package org.fundacionsiervos.management.customer.service;

import org.fundacionsiervos.management.change.service.Snapshots;
import org.fundacionsiervos.management.change.service.ChangeLogger;
import org.fundacionsiervos.management.change.entity.ChangedEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.customer.dto.CustomerRequestDTO;
import org.fundacionsiervos.management.customer.dto.CustomerResponseDTO;
import org.fundacionsiervos.management.customer.entity.Customer;
import org.fundacionsiervos.management.customer.exception.CustomerAlreadyExistsException;
import org.fundacionsiervos.management.customer.exception.CustomerNotFoundException;
import org.fundacionsiervos.management.customer.repository.CustomerRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class CustomerService {
    private static final int FIRST_CODE = 1;

    private final CustomerRepository customerRepository;
    private final ChangeLogger changeLogger;

    @Transactional(readOnly = true)
    public List<CustomerResponseDTO> findAll() {
        return customerRepository.findAllOrdered().stream().map(CustomerResponseDTO::from).toList();
    }

    @Transactional(readOnly = true)
    public CustomerResponseDTO findById(Long id) {
        return CustomerResponseDTO.from(get(id));
    }

    public Customer get(Long id) {
        return customerRepository.findById(id).orElseThrow(() -> new CustomerNotFoundException(id));
    }

    @Transactional
    public CustomerResponseDTO create(CustomerRequestDTO request) {
        Customer customer = new Customer();
        Integer max = customerRepository.findMaxCode();
        customer.setCode(max == null ? FIRST_CODE : max + 1);
        apply(customer, request);
        Customer saved = customerRepository.save(customer);
        changeLogger.created(ChangedEntity.CUSTOMER, saved.getId(), saved.getName());
        log.info("Customer created: id={}, code={}", saved.getId(), saved.getCode());
        return CustomerResponseDTO.from(saved);
    }

    @Transactional
    public CustomerResponseDTO update(Long id, CustomerRequestDTO request) {
        Customer customer = get(id);
        var before = Snapshots.of(customer);
        apply(customer, request);
        changeLogger.changed(ChangedEntity.CUSTOMER, id, customer.getName(), before, Snapshots.of(customer));
        log.info("Customer updated: id={}", id);
        return CustomerResponseDTO.from(customer);
    }

    private void apply(Customer customer, CustomerRequestDTO request) {
        String nationalId = clean(request.nationalId());
        if (nationalId != null) {
            customerRepository.findByNationalId(nationalId)
                    .filter(other -> !other.getId().equals(customer.getId()))
                    .ifPresent(other -> {
                        throw new CustomerAlreadyExistsException(nationalId, other.getName());
                    });
        }
        customer.setName(request.name().trim());
        customer.setNationalId(nationalId);
        customer.setAddress(clean(request.address()));
        customer.setPhone(clean(request.phone()));
        customer.setMobile(clean(request.mobile()));
        customer.setEmail(clean(request.email()));
    }

    private String clean(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
