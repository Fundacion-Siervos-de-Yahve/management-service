package org.fundacionsiervos.management.customer.repository;

import org.fundacionsiervos.management.customer.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {
    Optional<Customer> findByNationalId(String nationalId);

    @Query("SELECT MAX(c.code) FROM Customer c")
    Integer findMaxCode();

    @Query("SELECT c FROM Customer c ORDER BY c.name, c.code")
    List<Customer> findAllOrdered();
}
