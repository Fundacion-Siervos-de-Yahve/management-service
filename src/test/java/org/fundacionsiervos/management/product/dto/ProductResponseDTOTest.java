package org.fundacionsiervos.management.product.dto;

import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.fundacionsiervos.management.support.ProductTestData.*;
import static org.junit.jupiter.api.Assertions.*;

class ProductResponseDTOTest {

    @Test
    @DisplayName("maps product, supplier and category parts separately")
    void mapsAllParts() {
        var sc = supplierCategory(supplier(1L, "PR05"), category(2L, "03"));
        Product p = product(10L, "000010", "07", "Roja", "15.00", "10.00", AcquisitionType.QUITO, sc);

        ProductResponseDTO dto = ProductResponseDTO.from(p);

        assertEquals(10L, dto.id());
        assertEquals("000010", dto.sku());
        assertEquals("07", dto.code());
        assertEquals("Q-100", dto.quitoCode());
        assertEquals("Roja", dto.variant());
        assertEquals(AcquisitionType.QUITO, dto.acquisitionType());
        assertEquals("PR05", dto.supplier().code());
        assertEquals("03", dto.category().code());
        assertEquals(2L, dto.category().id());
    }

    @Test
    @DisplayName("a product without supplier-category does not cause NPE")
    void nullSupplierCategory() {
        Product p = product(10L, "000010", "07", null, "15.00", "10.00", AcquisitionType.GYE_COMPRADA, null);

        ProductResponseDTO dto = assertDoesNotThrow(() -> ProductResponseDTO.from(p));

        assertEquals("07", dto.code());
    }
}
