package org.fundacionsiervos.management.inventory.service;

import static org.fundacionsiervos.management.inventory.InventoryConstants.INITIAL_BALANCE;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.inventory.dto.InventoryExitRequestDTO;
import org.fundacionsiervos.management.inventory.dto.InventoryExitResponseDTO;
import org.fundacionsiervos.management.inventory.dto.InventoryMovementResponseDTO;
import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.inventory.exception.InvalidMovementException;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.InvalidProductIdsException;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.supplier.exception.SupplierNotFoundException;
import org.fundacionsiervos.management.supplier.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryExitService {
    private final InventoryMovementRepository movementRepository;
    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final PeriodGuard periodGuard;
    private final StockService stockService;

    /** One transaction: if any line would leave a negative balance on any date, nothing is saved. */
    @Transactional
    public List<InventoryExitResponseDTO> registerExit(InventoryExitRequestDTO request) {
        if (!request.reason().allows(MovementDirection.OUT)) {
            throw new InvalidMovementException("El motivo " + request.reason() + " no es un motivo de egreso");
        }
        if (request.movementDate().isAfter(LocalDate.now())) {
            throw new InvalidMovementException("La fecha del egreso no puede ser futura");
        }
        periodGuard.assertOpen(request.movementDate());
        if (!supplierRepository.existsById(request.supplierId())) {
            throw new SupplierNotFoundException(request.supplierId());
        }
        String reference = request.reference() == null || request.reference().isBlank()
                ? null : request.reference().trim();

        MovementLinesValidator.assertNoRepeatedProducts(request.lines().stream().map(l -> l.productId()).toList());

        log.debug("Registering exit: supplierId={}, reason={}, date={}, lines={}",
                request.supplierId(), request.reason(), request.movementDate(), request.lines().size());

        List<InventoryExitResponseDTO> created = request.lines().stream().map(line -> {
            Product product = productRepository.findByIdWithDetails(line.productId())
                    .orElseThrow(() -> new ProductNotFoundException(line.productId()));
            if (!product.getSupplier().getId().equals(request.supplierId())) {
                throw new InvalidProductIdsException();
            }
            InventoryMovement related = null;
            if (line.relatedMovementId() != null) {
                related = movementRepository.findById(line.relatedMovementId())
                        .orElseThrow(() -> new InvalidMovementException(
                                "El movimiento relacionado " + line.relatedMovementId() + " no existe"));
                if (!related.getProduct().getId().equals(product.getId())) {
                    throw new InvalidMovementException("El movimiento relacionado pertenece a otro producto");
                }
            }

            int previous = stockService.getStock(product.getId(), null);
            InventoryMovement saved = movementRepository.save(InventoryMovement.builder()
                    .product(product)
                    .direction(MovementDirection.OUT)
                    .reason(request.reason())
                    .quantity(line.quantity())
                    .movementDate(request.movementDate())
                    .reference(reference)
                    .relatedMovement(related)
                    .build());

            assertNoNegativeBalance(product.getId(), request.movementDate());
            return new InventoryExitResponseDTO(InventoryMovementResponseDTO.from(saved),
                    previous, stockService.getStock(product.getId(), null));
        }).toList();

        log.info("Exit registered: supplierId={}, reason={}, date={}, lines={}",
                request.supplierId(), request.reason(), request.movementDate(), created.size());
        return created;
    }

    private void assertNoNegativeBalance(Long productId, LocalDate from) {
        int balance = INITIAL_BALANCE;
        for (InventoryMovement m : movementRepository.findAllByProductIdOrderByMovementDateAscIdAsc(productId)) {
            balance += m.getDirection() == MovementDirection.IN ? m.getQuantity() : -m.getQuantity();
            if (balance < 0 && !m.getMovementDate().isBefore(from)) {
                log.warn("Insufficient stock: productId={}, exit date={}", productId, from);
                throw new InvalidMovementException("Existencias insuficientes: el saldo quedaría en " + balance
                        + " el " + m.getMovementDate());
            }
        }
    }
}
