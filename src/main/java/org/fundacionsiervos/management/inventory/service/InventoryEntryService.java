package org.fundacionsiervos.management.inventory.service;

import java.time.Clock;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.inventory.dto.InventoryEntryRequestDTO;
import org.fundacionsiervos.management.inventory.dto.InventoryMovementResponseDTO;
import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.entity.MovementDirection;
import org.fundacionsiervos.management.inventory.entity.MovementReason;
import org.fundacionsiervos.management.inventory.exception.InvalidMovementException;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.InvalidProductIdsException;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.product.service.ProductService;
import org.fundacionsiervos.management.supplier.exception.SupplierNotFoundException;
import org.fundacionsiervos.management.supplier.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class InventoryEntryService {
    private final Clock clock;
    private static final Set<MovementReason> COST_REQUIRED = Set.of(MovementReason.PURCHASE, MovementReason.CONSIGNMENT);

    private final InventoryMovementRepository movementRepository;
    private final ProductRepository productRepository;
    private final SupplierRepository supplierRepository;
    private final PeriodGuard periodGuard;
    private final DocumentNumberService documentNumbers;
    private final ProductService productService;

    /** All lines are saved in one transaction: any failure rolls everything back. */
    @Transactional
    public List<InventoryMovementResponseDTO> registerEntry(InventoryEntryRequestDTO request) {
        if (!request.reason().allows(MovementDirection.IN) || !request.reason().isManual()) {
            throw new InvalidMovementException("El motivo " + request.reason() + " no es un motivo de ingreso");
        }
        if (request.movementDate().isAfter(LocalDate.now(clock))) {
            throw new InvalidMovementException("La fecha del ingreso no puede ser futura");
        }
        periodGuard.assertOpen(request.movementDate());
        if (!supplierRepository.existsById(request.supplierId())) {
            throw new SupplierNotFoundException(request.supplierId());
        }

        UUID batchId = UUID.randomUUID();
        String reference = request.reference() == null || request.reference().isBlank()
                ? null : request.reference().trim();

        String documentCode = documentNumbers.next(DocumentNumberService.ENTRY_PREFIX, request.movementDate());
        MovementLinesValidator.assertNoRepeatedProducts(request.lines().stream().map(l -> l.productId()).toList());

        log.debug("Registering entry: supplierId={}, reason={}, date={}, lines={}",
                request.supplierId(), request.reason(), request.movementDate(), request.lines().size());

        List<InventoryMovementResponseDTO> created = request.lines().stream().map(line -> {
            Product product = productRepository.findByIdWithDetails(line.productId())
                    .orElseThrow(() -> new ProductNotFoundException(line.productId()));
            if (!product.getSupplier().getId().equals(request.supplierId())) {
                throw new InvalidProductIdsException();
            }
            if (COST_REQUIRED.contains(request.reason()) && line.unitCost() == null) {
                throw new InvalidMovementException("El costo unitario es obligatorio para el motivo " + request.reason());
            }

            InventoryMovement saved = movementRepository.save(InventoryMovement.builder()
                    .product(product)
                    .direction(MovementDirection.IN)
                    .reason(request.reason())
                    .quantity(line.quantity())
                    .movementDate(request.movementDate())
                    .reference(reference)
                    .documentCode(documentCode)
                    .unitCost(line.unitCost())
                    .build());

            if (line.newCostPrice() != null || line.newSalePrice() != null) {
                productService.applyPriceChange(product, line.newCostPrice(), line.newSalePrice(), batchId);
            }
            return InventoryMovementResponseDTO.from(saved);
        }).toList();

        log.info("Entry registered: supplierId={}, reason={}, date={}, lines={}, batchId={}",
                request.supplierId(), request.reason(), request.movementDate(), created.size(), batchId);
        return created;
    }
}
