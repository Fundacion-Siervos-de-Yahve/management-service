package org.fundacionsiervos.management.inventory.service;

import static org.fundacionsiervos.management.inventory.InventoryConstants.INITIAL_BALANCE;

import lombok.RequiredArgsConstructor;
import org.fundacionsiervos.management.inventory.dto.KardexEntryDTO;
import org.fundacionsiervos.management.inventory.dto.KardexResponseDTO;
import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
public class KardexService {
    private final ProductRepository productRepository;
    private final InventoryMovementRepository movementRepository;

    /** Read-only history ordered by date then id, with the running balance after each movement. */
    @Transactional(readOnly = true)
    public KardexResponseDTO getKardex(Long productId) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new ProductNotFoundException(productId));

        List<KardexEntryDTO> entries = new ArrayList<>();
        int balance = INITIAL_BALANCE;
        for (InventoryMovement m : movementRepository.findAllByProductIdOrderByMovementDateAscIdAsc(productId)) {
            balance += m.getDirection() == MovementDirection.IN ? m.getQuantity() : -m.getQuantity();
            entries.add(new KardexEntryDTO(m.getId(), m.getMovementDate(), m.getDirection(), m.getReason(),
                    m.getQuantity(), m.getReference(), m.getUnitCost(), m.getAcquisitionType(),
                    m.getRelatedMovement() == null ? null : m.getRelatedMovement().getId(), balance));
        }
        return new KardexResponseDTO(product.getId(), product.getCode(), product.getName(),
                product.getVariant(), entries, balance);
    }
}
