package org.fundacionsiervos.management.inventory;

import org.fundacionsiervos.management.inventory.repository.InventoryMovementRepository;
import org.fundacionsiervos.management.inventory.service.StockService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class StockServiceTest {
    @Mock InventoryMovementRepository repo;
    @InjectMocks StockService service;

    @Test
    void nullSumIsZero() {
        when(repo.sumStock(1L, null)).thenReturn(null);
        assertEquals(0, service.getStock(1L, null));
    }

    @Test
    void returnsSum() {
        when(repo.sumStock(1L, null)).thenReturn(7L);
        assertEquals(7, service.getStock(1L, null));
    }

    @Test
    void emptyBreakdown() {
        when(repo.sumStockByAcquisitionType(1L, null)).thenReturn(List.of());
        assertTrue(service.getStockByAcquisitionType(1L, null).isEmpty());
    }
}
