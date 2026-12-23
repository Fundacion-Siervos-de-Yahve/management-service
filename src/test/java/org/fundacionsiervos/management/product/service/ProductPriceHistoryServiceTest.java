package org.fundacionsiervos.management.product.service;

import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.entity.ProductPriceHistory;
import org.fundacionsiervos.management.product.repository.ProductPriceHistoryRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

import static org.fundacionsiervos.management.support.ProductTestData.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class ProductPriceHistoryServiceTest {

    @Mock
    private ProductPriceHistoryRepository repository;

    @org.mockito.Spy java.time.Clock clock = java.time.Clock.systemDefaultZone();
    @InjectMocks
    private ProductPriceHistoryService service;

    private Product newProduct() {
        return product(1L, "01", null, "15.00", "10.00", AcquisitionType.GYE_COMPRADA,
                supplier(1L, "PR01"), category(1L, "01"));
    }

    @Test
    @DisplayName("initial price: previous equals new and there is no batch")
    void initialPrice() {
        Product p = newProduct();

        service.logInitialPrice(p);

        ArgumentCaptor<ProductPriceHistory> captor = ArgumentCaptor.forClass(ProductPriceHistory.class);
        verify(repository).save(captor.capture());
        ProductPriceHistory h = captor.getValue();
        assertSame(p, h.getProduct());
        assertEquals(h.getPreviousPrice(), h.getNewPrice());
        assertEquals(h.getPreviousCost(), h.getNewCost());
        assertEquals(0, new BigDecimal("5.00").compareTo(h.getUtility()));
        assertNull(h.getBatchId());
        assertNotNull(h.getUpdatedAt());
    }

    @Test
    @DisplayName("price update: stores old values, new values, utility and batchId")
    void priceUpdate() {
        Product p = newProduct();
        p.setCurrentSalePrice(new BigDecimal("30.00"));
        p.setCurrentCostPrice(new BigDecimal("12.00"));
        p.setUtility(new BigDecimal("18.00"));

        LocalDateTime before = LocalDateTime.now().minusSeconds(1);
        service.logPriceUpdate(p, new BigDecimal("15.00"), new BigDecimal("10.00"), UUID.fromString("00000000-0000-0000-0000-000000000077"));

        ArgumentCaptor<ProductPriceHistory> captor = ArgumentCaptor.forClass(ProductPriceHistory.class);
        verify(repository).save(captor.capture());
        ProductPriceHistory h = captor.getValue();
        assertEquals(new BigDecimal("15.00"), h.getPreviousPrice());
        assertEquals(new BigDecimal("30.00"), h.getNewPrice());
        assertEquals(new BigDecimal("10.00"), h.getPreviousCost());
        assertEquals(new BigDecimal("12.00"), h.getNewCost());
        assertEquals(new BigDecimal("18.00"), h.getUtility());
        assertEquals(UUID.fromString("00000000-0000-0000-0000-000000000077"), h.getBatchId());
        assertTrue(h.getUpdatedAt().isAfter(before));
    }
}
