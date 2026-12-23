package org.fundacionsiervos.management.inventory;

import org.fundacionsiervos.management.category.entity.Category;
import org.fundacionsiervos.management.inventory.dto.InventoryEntryRequestDTO;
import org.fundacionsiervos.management.inventory.dto.InventoryEntryRequestDTO.Line;
import org.fundacionsiervos.management.inventory.entity.InventoryMovement;
import org.fundacionsiervos.management.inventory.entity.MovementReason;
import org.fundacionsiervos.management.inventory.exception.InvalidMovementException;
import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.inventory.service.InventoryEntryService;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.InvalidProductIdsException;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.product.service.ProductService;
import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.fundacionsiervos.management.supplier.exception.SupplierNotFoundException;
import org.fundacionsiervos.management.supplier.repository.SupplierRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.fundacionsiervos.management.support.ProductTestData.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class InventoryEntryServiceTest {
    @Mock InventoryMovementRepository movements;
    @Mock ProductRepository products;
    @Mock SupplierRepository suppliers;
    @Mock ProductService productService;
    @Mock org.fundacionsiervos.management.inventory.service.PeriodGuard periodGuard;
    @Mock org.fundacionsiervos.management.inventory.service.DocumentNumberService documentNumbers;
    @org.mockito.Spy java.time.Clock clock = java.time.Clock.systemDefaultZone();
    @InjectMocks InventoryEntryService service;

    Supplier supplier = supplier(1L, "PR01");
    Category category = category(1L, "01");
    Product product = product(10L, "01", null, "15.00", "10.00", AcquisitionType.GYE_COMPRADA, supplier, category);
    LocalDate today = LocalDate.now();

    @BeforeEach
    void setUp() {
        when(suppliers.existsById(1L)).thenReturn(true);
        when(products.findByIdWithDetails(10L)).thenReturn(Optional.of(product));
        when(movements.save(any(InventoryMovement.class))).thenAnswer(i -> i.getArgument(0));
    }

    private InventoryEntryRequestDTO req(MovementReason r, LocalDate d, Line... lines) {
        return new InventoryEntryRequestDTO(1L, r, d, " ref ", List.of(lines));
    }

    private Line line(int q, String cost) {
        return new Line(10L, q, cost == null ? null : new BigDecimal(cost), null, null);
    }

    @Test
    void savesMovementWithSnapshotAndTrimmedReference() {
        var res = service.registerEntry(req(MovementReason.PURCHASE, today, line(5, "10.00")));
        ArgumentCaptor<InventoryMovement> c = ArgumentCaptor.forClass(InventoryMovement.class);
        verify(movements).save(c.capture());
        assertEquals("ref", c.getValue().getReference());
        assertEquals(AcquisitionType.GYE_COMPRADA, c.getValue().getAcquisitionType());
        assertEquals(5, res.getFirst().quantity());
    }

    @Test
    void rejectsExitReason() {
        assertThrows(InvalidMovementException.class,
                () -> service.registerEntry(req(MovementReason.REPAIR, today, line(1, "1"))));
    }

    @Test
    void rejectsFutureDate() {
        assertThrows(InvalidMovementException.class,
                () -> service.registerEntry(req(MovementReason.PURCHASE, today.plusDays(1), line(1, "1"))));
    }

    @Test
    void costRequiredForPurchaseAndConsignment() {
        assertThrows(InvalidMovementException.class,
                () -> service.registerEntry(req(MovementReason.PURCHASE, today, line(1, null))));
        assertThrows(InvalidMovementException.class,
                () -> service.registerEntry(req(MovementReason.CONSIGNMENT, today, line(1, null))));
        assertDoesNotThrow(() -> service.registerEntry(req(MovementReason.CUSTOMER_RETURN, today, line(1, null))));
    }

    @Test
    void unknownSupplierProductAndForeignProduct() {
        when(suppliers.existsById(1L)).thenReturn(false);
        assertThrows(SupplierNotFoundException.class,
                () -> service.registerEntry(req(MovementReason.PURCHASE, today, line(1, "1"))));
        when(suppliers.existsById(1L)).thenReturn(true);
        assertThrows(ProductNotFoundException.class, () -> service.registerEntry(req(MovementReason.PURCHASE, today,
                new Line(99L, 1, BigDecimal.ONE, null, null))));
        product = product(10L, "01", null, "15.00", "10.00", AcquisitionType.GYE_COMPRADA, supplier(2L, "PR02"), category);
        when(products.findByIdWithDetails(10L)).thenReturn(Optional.of(product));
        assertThrows(InvalidProductIdsException.class,
                () -> service.registerEntry(req(MovementReason.PURCHASE, today, line(1, "1"))));
    }

    @Test
    void appliesPriceChangeOnlyWhenSent() {
        service.registerEntry(req(MovementReason.PURCHASE, today, line(1, "1")));
        verify(productService, never()).applyPriceChange(any(), any(), any(), any());
        service.registerEntry(req(MovementReason.PURCHASE, today,
                new Line(10L, 1, BigDecimal.ONE, new BigDecimal("20"), null)));
        verify(productService).applyPriceChange(eq(product), isNull(), eq(new BigDecimal("20")), any());
    }
}
