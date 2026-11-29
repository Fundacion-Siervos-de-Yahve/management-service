package org.fundacionsiervos.management.supplier.service;

import org.fundacionsiervos.management.category.exception.CategoryNotFoundException;
import org.fundacionsiervos.management.category.repository.CategoryRepository;
import org.fundacionsiervos.management.supplier.entity.SupplierCategory;
import org.fundacionsiervos.management.supplier.exception.SupplierNotFoundException;
import org.fundacionsiervos.management.supplier.repository.SupplierCategoryRepository;
import org.fundacionsiervos.management.supplier.repository.SupplierRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.fundacionsiervos.management.support.ProductTestData.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SupplierCategoryServiceTest {

    @Mock
    private SupplierCategoryRepository supplierCategoryRepository;
    @Mock
    private SupplierRepository supplierRepository;
    @Mock
    private CategoryRepository categoryRepository;

    @InjectMocks
    private SupplierCategoryService service;

    @Test
    @DisplayName("findOrCreate returns the existing association without saving")
    void returnsExisting() {
        SupplierCategory existing = supplierCategory(supplier(1L, "PR01"), category(2L, "03"));
        when(supplierCategoryRepository.findBySupplierIdAndCategoryId(1L, 2L)).thenReturn(Optional.of(existing));

        assertSame(existing, service.findOrCreate(1L, 2L));
        verify(supplierCategoryRepository, never()).save(any());
    }

    @Test
    @DisplayName("findOrCreate creates the association when missing")
    void createsWhenMissing() {
        when(supplierCategoryRepository.findBySupplierIdAndCategoryId(1L, 2L)).thenReturn(Optional.empty());
        when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier(1L, "PR01")));
        when(categoryRepository.findById(2L)).thenReturn(Optional.of(category(2L, "03")));
        when(supplierCategoryRepository.save(any(SupplierCategory.class))).thenAnswer(i -> i.getArgument(0));

        SupplierCategory created = service.findOrCreate(1L, 2L);

        assertEquals(1L, created.getSupplier().getId());
        assertEquals(2L, created.getCategory().getId());
    }

    @Test
    @DisplayName("findOrCreate fails with 404 for an unknown supplier")
    void unknownSupplier() {
        when(supplierCategoryRepository.findBySupplierIdAndCategoryId(1L, 2L)).thenReturn(Optional.empty());
        when(supplierRepository.findById(1L)).thenReturn(Optional.empty());

        assertThrows(SupplierNotFoundException.class, () -> service.findOrCreate(1L, 2L));
    }

    @Test
    @DisplayName("findOrCreate fails with 404 for an unknown category")
    void unknownCategory() {
        when(supplierCategoryRepository.findBySupplierIdAndCategoryId(1L, 2L)).thenReturn(Optional.empty());
        when(supplierRepository.findById(1L)).thenReturn(Optional.of(supplier(1L, "PR01")));
        when(categoryRepository.findById(2L)).thenReturn(Optional.empty());

        assertThrows(CategoryNotFoundException.class, () -> service.findOrCreate(1L, 2L));
    }

    @Test
    @DisplayName("updateCodesBySupplier rewrites supplier + category code")
    void updatesCodesBySupplier() {
        SupplierCategory sc = supplierCategory(supplier(1L, "PR01"), category(2L, "03"));
        when(supplierCategoryRepository.findAllBySupplierIdWithDetails(1L)).thenReturn(List.of(sc));

        service.updateCodesBySupplier(1L, "PR09");

        assertEquals("PR0903", sc.getSupplierCategoryCode());
    }

    @Test
    @DisplayName("updateCodesByCategory rewrites supplier + category code")
    void updatesCodesByCategory() {
        SupplierCategory sc = supplierCategory(supplier(1L, "PR01"), category(2L, "03"));
        when(supplierCategoryRepository.findAllByCategoryIdWithDetails(2L)).thenReturn(List.of(sc));

        service.updateCodesByCategory(2L, "07");

        assertEquals("PR0107", sc.getSupplierCategoryCode());
    }

    @Test
    @DisplayName("updating codes with no associations is a no-op")
    void noAssociations() {
        when(supplierCategoryRepository.findAllBySupplierIdWithDetails(1L)).thenReturn(List.of());
        when(supplierCategoryRepository.findAllByCategoryIdWithDetails(2L)).thenReturn(List.of());

        assertDoesNotThrow(() -> service.updateCodesBySupplier(1L, "PR09"));
        assertDoesNotThrow(() -> service.updateCodesByCategory(2L, "07"));
    }
}
