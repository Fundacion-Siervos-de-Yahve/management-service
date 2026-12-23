package org.fundacionsiervos.management.inventory;

import org.fundacionsiervos.management.inventory.dto.InventoryExitRequestDTO;
import org.fundacionsiervos.management.inventory.dto.InventoryExitRequestDTO.Line;
import org.fundacionsiervos.management.inventory.entity.*;
import org.fundacionsiervos.management.inventory.exception.InvalidMovementException;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.inventory.service.InventoryExitService;
import org.fundacionsiervos.management.inventory.service.StockService;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.InvalidProductIdsException;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.supplier.repository.SupplierRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.fundacionsiervos.management.support.ProductTestData.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InventoryExitServiceTest {
    @Mock InventoryMovementRepository movements;
    @Mock ProductRepository products;
    @Mock SupplierRepository suppliers;
    @Mock StockService stock;
    @Mock org.fundacionsiervos.management.inventory.service.PeriodGuard periodGuard;
    @Mock org.fundacionsiervos.management.inventory.service.DocumentNumberService documentNumbers;
    @Mock org.fundacionsiervos.management.sale.repository.SaleRepository saleRepository;
    @org.mockito.Spy java.time.Clock clock = java.time.Clock.systemDefaultZone();
    @InjectMocks InventoryExitService service;

    Product product = product(10L, "01", null, "15.00", "10.00", AcquisitionType.GYE_COMPRADA,
            supplier(1L, "PR01"), category(1L, "01"));
    List<InventoryMovement> stored = new ArrayList<>();
    LocalDate today = LocalDate.now();

    @BeforeEach
    void setUp() {
        when(suppliers.existsById(1L)).thenReturn(true);
        when(products.findByIdWithDetails(10L)).thenReturn(Optional.of(product));
        when(movements.save(any())).thenAnswer(i -> { stored.add(i.getArgument(0)); return i.getArgument(0); });
        when(movements.findAllByProductIdOrderByMovementDateAscIdAsc(10L)).thenReturn(stored);
        when(stock.getStock(10L, null)).thenReturn(10, 8);
        stored.add(in(10, today.minusDays(10)));
    }

    InventoryMovement in(int q, LocalDate d) {
        return InventoryMovement.builder().product(product).direction(MovementDirection.IN)
                .reason(MovementReason.PURCHASE).quantity(q).movementDate(d).build();
    }

    InventoryExitRequestDTO req(MovementReason r, LocalDate d, int q) {
        return new InventoryExitRequestDTO(1L, r, d, null, List.of(new Line(10L, q, null)));
    }

    @Test
    void returnsPreviousAndCurrentStock() {
        var res = service.registerExit(req(MovementReason.REPAIR, today, 2));
        assertEquals(10, res.getFirst().previousStock());
        assertEquals(8, res.getFirst().currentStock());
    }

    @Test
    void rejectsMoreThanAvailable() {
        assertThrows(InvalidMovementException.class, () -> service.registerExit(req(MovementReason.REPAIR, today, 11)));
    }

    @Test
    void rejectsPastExitThatBreaksLaterBalance() {
        stored.add(InventoryMovement.builder().product(product).direction(MovementDirection.OUT)
                .reason(MovementReason.REPAIR).quantity(8).movementDate(today.minusDays(2)).build());
        // exit of 5 dated before the existing exit of 8: 10-5=5, then 5-8<0
        assertThrows(InvalidMovementException.class,
                () -> service.registerExit(req(MovementReason.REPAIR, today.minusDays(5), 5)));
    }

    @Test
    void rejectsEntryReasonFutureDateForeignAndUnknown() {
        assertThrows(InvalidMovementException.class, () -> service.registerExit(req(MovementReason.PURCHASE, today, 1)));
        assertThrows(InvalidMovementException.class, () -> service.registerExit(req(MovementReason.REPAIR, today.plusDays(1), 1)));
        assertThrows(ProductNotFoundException.class, () -> service.registerExit(new InventoryExitRequestDTO(
                1L, MovementReason.REPAIR, today, null, List.of(new Line(99L, 1, null)))));
    }

    @Test
    void rejectsProductOfAnotherSupplier() {
        when(suppliers.existsById(2L)).thenReturn(true);
        assertThrows(InvalidProductIdsException.class, () -> service.registerExit(new InventoryExitRequestDTO(
                2L, MovementReason.REPAIR, today, null, List.of(new Line(10L, 1, null)))));
    }

    @Test
    void relatedMovementMustExist() {
        when(movements.findById(5L)).thenReturn(Optional.empty());
        assertThrows(InvalidMovementException.class, () -> service.registerExit(new InventoryExitRequestDTO(
                1L, MovementReason.REPAIR, today, null, List.of(new Line(10L, 1, 5L)))));
    }
}
