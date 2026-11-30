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
        Product p = product(10L, "07", "Roja", "15.00", "10.00", AcquisitionType.QUITO, supplier(1L, "PR05"), category(2L, "03"));

        ProductResponseDTO dto = ProductResponseDTO.from(p);

        assertEquals(10L, dto.id());
        assertEquals("07", dto.code());
        assertEquals("Q-100", dto.quitoCode());
        assertEquals("Roja", dto.variant());
        assertEquals(AcquisitionType.QUITO, dto.acquisitionType());
        assertEquals("PR05", dto.supplier().code());
        assertEquals("050307", dto.fullCode());
        assertEquals("03", dto.category().code());
        assertEquals(2L, dto.category().id());
    }

}
