package org.fundacionsiervos.management.obligation.service;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.obligation.dto.ReceivableDTO;
import org.fundacionsiervos.management.sale.entity.Sale;
import org.fundacionsiervos.management.sale.entity.SaleStatus;
import org.fundacionsiervos.management.sale.repository.SaleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReceivableService {
    private final SaleRepository saleRepository;
    private final Clock clock;

    /** Valid notes with a balance, the closest deadline first. */
    @Transactional(readOnly = true)
    public List<ReceivableDTO> findAll() {
        LocalDate today = LocalDate.now(clock);
        return saleRepository.findAllWithCustomer().stream()
                .filter(sale -> sale.getStatus() == SaleStatus.ACTIVE && sale.getBalance().signum() > 0)
                .map(sale -> toDto(sale, today))
                .sorted(Comparator.comparing(ReceivableDTO::dueDate, Comparator.nullsLast(Comparator.naturalOrder())))
                .toList();
    }

    private ReceivableDTO toDto(Sale sale, LocalDate today) {
        var customer = sale.getCustomer();
        return new ReceivableDTO(sale.getId(), sale.getNumber(), sale.getSaleDate(), sale.getDueDate(), sale.getType(),
                customer.getId(), customer.getName(),
                customer.getMobile() != null ? customer.getMobile() : customer.getPhone(),
                sale.getTotal(), sale.getPaid(), sale.getBalance(),
                sale.getDueDate() != null && sale.getDueDate().isBefore(today));
    }
}
