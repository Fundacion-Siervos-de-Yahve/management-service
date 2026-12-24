package org.fundacionsiervos.management.product.service;

import org.fundacionsiervos.management.category.component.CategoryCodeFormatter;
import org.fundacionsiervos.management.common.code.CodeGenerator;
import org.fundacionsiervos.management.product.dto.*;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.IllegalProductException;
import org.fundacionsiervos.management.product.exception.InvalidQuitoModalityException;
import org.fundacionsiervos.management.product.exception.InvalidProductIdsException;
import org.fundacionsiervos.management.product.exception.ProductAlreadyExistsException;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.category.entity.Category;
import org.fundacionsiervos.management.category.repository.CategoryRepository;
import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.fundacionsiervos.management.supplier.repository.SupplierRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.fundacionsiervos.management.common.GlobalConstants.QUITO_SUPPLIER_CODE;
import static org.fundacionsiervos.management.support.ProductTestData.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ProductServiceTest {

    private static final Long SUPPLIER_ID = 1L;
    private static final Long CATEGORY_ID = 2L;
    private static final Long QUITO_SUPPLIER_ID = 9L;

    @Mock
    private ProductRepository productRepository;
    @Mock
    private SupplierRepository supplierRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    private ProductPriceHistoryService productPriceHistoryService;
    @Spy
    private CategoryCodeFormatter categoryCodeFormatter;
    @Spy
    private CodeGenerator codeGenerator;

    @Mock
    private org.fundacionsiervos.management.change.service.ChangeLogger changeLogger;

    @InjectMocks
    private ProductService productService;

    private Supplier supplier;
    private Category category;

    @BeforeEach
    void setUp() {
        supplier = supplier(SUPPLIER_ID, "PR21");
        category = category(CATEGORY_ID, "03");
        when(supplierRepository.findById(SUPPLIER_ID)).thenReturn(Optional.of(supplier));
        when(categoryRepository.findById(CATEGORY_ID)).thenReturn(Optional.of(category));
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            ReflectionTestUtils.setField(p, "id", 100L);
            return p;
        });
    }

    private ProductRequestDTO createRequest(String code, String quitoCode, String variant, AcquisitionType type) {
        return new ProductRequestDTO(code, quitoCode, "  Bandera  ", variant,
                new BigDecimal("15.00"), new BigDecimal("10.00"), type, CATEGORY_ID, SUPPLIER_ID);
    }

    private Product baseProduct(String code, String variant, AcquisitionType type) {
        return product(10L, code, variant, "15.00", "10.00", type, supplier, category);
    }

    @Nested
    @DisplayName("createProduct")
    class CreateProduct {

        @Test
        @DisplayName("autogenerates the next code per supplier and category when none is sent")
        void autogeneratesCodePerSupplier() {
            when(productRepository.findCodesBySupplierIdAndCategoryId(SUPPLIER_ID, CATEGORY_ID))
                    .thenReturn(List.of("01", "02", "03", "04"));

            ProductResponseDTO response = productService.createProduct(
                    createRequest("", null, null, AcquisitionType.GYE_COMPRADA));

            assertEquals("05", response.code());
        }

        @Test
        @DisplayName("starts at 01 for a supplier without products")
        void startsAtOne() {
            when(productRepository.findCodesBySupplierIdAndCategoryId(SUPPLIER_ID, CATEGORY_ID)).thenReturn(List.of());

            ProductResponseDTO response = productService.createProduct(
                    createRequest("", null, null, AcquisitionType.GYE_COMPRADA));

            assertEquals("01", response.code());
        }

        @Test
        @DisplayName("does not fail with NPE when code is null (code is optional)")
        void nullCodeIsAutogenerated() {
            when(productRepository.findCodesBySupplierIdAndCategoryId(SUPPLIER_ID, CATEGORY_ID)).thenReturn(List.of());

            ProductResponseDTO response = assertDoesNotThrow(() -> productService.createProduct(
                    createRequest(null, null, null, AcquisitionType.GYE_COMPRADA)));

            assertEquals("01", response.code());
        }

        @Test
        @DisplayName("formats an explicit code to at least 2 digits")
        void formatsExplicitCode() {
            ProductResponseDTO response = productService.createProduct(
                    createRequest("7", null, null, AcquisitionType.GYE_COMPRADA));

            assertEquals("07", response.code());
        }

        @Test
        @DisplayName("rejects an explicit code that already exists for the supplier")
        void rejectsDuplicateCode() {
            when(productRepository.existsBySupplierIdAndCategoryIdAndCode(SUPPLIER_ID, CATEGORY_ID, "07")).thenReturn(true);

            assertThrows(ProductAlreadyExistsException.class, () -> productService.createProduct(
                    createRequest("7", null, null, AcquisitionType.GYE_COMPRADA)));
            verify(productRepository, never()).save(any());
        }

        @Test
        @DisplayName("QUITO: the Quito supplier stores quitoCode and forces acquisition type QUITO")
        void quitoProduct() {
            Supplier quito = supplier(QUITO_SUPPLIER_ID, QUITO_SUPPLIER_CODE);
            when(supplierRepository.findById(QUITO_SUPPLIER_ID)).thenReturn(Optional.of(quito));

            ProductResponseDTO response = productService.createProduct(new ProductRequestDTO("", " Q-100 ", "Bandera",
                    null, new BigDecimal("15.00"), new BigDecimal("10.00"), null, CATEGORY_ID, QUITO_SUPPLIER_ID));

            assertEquals(AcquisitionType.QUITO, response.acquisitionType());
            assertEquals("Q-100", response.quitoCode());
        }

        @Test
        @DisplayName("QUITO modality is rejected for a supplier that is not Quito")
        void quitoCodeWithOtherSupplierIsRejected() {
            assertThrows(InvalidQuitoModalityException.class, () -> productService.createProduct(
                    createRequest("", "Q-100", null, null)));
            verify(productRepository, never()).save(any());
        }

        @Test
        @DisplayName("an article of the Quito supplier must carry a Quito code")
        void quitoSupplierWithoutQuitoCodeIsRejected() {
            Supplier quito = supplier(QUITO_SUPPLIER_ID, QUITO_SUPPLIER_CODE);
            when(supplierRepository.findById(QUITO_SUPPLIER_ID)).thenReturn(Optional.of(quito));

            assertThrows(InvalidQuitoModalityException.class, () -> productService.createProduct(new ProductRequestDTO(
                    "", null, "Bandera", null, new BigDecimal("15.00"), new BigDecimal("10.00"),
                    AcquisitionType.GYE_COMPRADA, CATEGORY_ID, QUITO_SUPPLIER_ID)));
        }

        @Test
        @DisplayName("GYE: quitoCode is null")
        void gyeProductHasNoQuitoCode() {
            ProductResponseDTO response = productService.createProduct(
                    createRequest("", null, null, AcquisitionType.GYE_CONSIGNACION));

            assertNull(response.quitoCode());
            assertEquals(AcquisitionType.GYE_CONSIGNACION, response.acquisitionType());
        }

        @Test
        @DisplayName("calculates utility as sale - cost and trims the name")
        void calculatesUtility() {
            ProductResponseDTO response = productService.createProduct(
                    createRequest("", null, null, AcquisitionType.GYE_COMPRADA));

            assertEquals(0, new BigDecimal("5.00").compareTo(response.utility()));
            assertEquals("Bandera", response.name());
        }

        @Test
        @DisplayName("blank variant is stored as no variant")
        void blankVariantIsNull() {
            ProductResponseDTO response = productService.createProduct(
                    createRequest("", null, "   ", AcquisitionType.GYE_COMPRADA));

            assertNull(response.variant());
        }

        @Test
        @DisplayName("normalizes variant: trim and collapse inner whitespace")
        void normalizesVariant() {
            ProductResponseDTO response = productService.createProduct(
                    createRequest("", null, "  Rojo    oscuro ", AcquisitionType.GYE_COMPRADA));

            assertEquals("Rojo oscuro", response.variant());
        }

        @Test
        @DisplayName("records the initial price in history")
        void logsInitialPrice() {
            productService.createProduct(createRequest("", null, null, AcquisitionType.GYE_COMPRADA));

            verify(productPriceHistoryService).logInitialPrice(any(Product.class));
        }
    }

    @Nested
    @DisplayName("createVariant")
    class CreateVariant {

        private Product template;

        @BeforeEach
        void init() {
            template = baseProduct("01", null, AcquisitionType.QUITO);
            when(productRepository.findAllBySupplierIdAndCategoryIdAndCode(SUPPLIER_ID, CATEGORY_ID, "01"))
                    .thenReturn(List.of(template));
        }

        @Test
        @DisplayName("inherits everything but the variant, prices included when not sent")
        void inheritsEverything() {
            ProductResponseDTO response = productService.createVariant(
                    new CreateVariantRequestDTO(SUPPLIER_ID, CATEGORY_ID, "1", "Roja", null, null));

            assertEquals("Roja", response.variant());
            assertEquals("01", response.code());
            assertEquals("Bandera", response.name());
            assertEquals("Q-100", response.quitoCode());
            assertEquals(AcquisitionType.QUITO, response.acquisitionType());
            assertEquals(0, new BigDecimal("15.00").compareTo(response.currentSalePrice()));
            assertEquals(0, new BigDecimal("10.00").compareTo(response.currentCostPrice()));
            assertEquals(0, new BigDecimal("5.00").compareTo(response.utility()));
            assertEquals(CATEGORY_ID, response.category().id());
            assertEquals(SUPPLIER_ID, response.supplier().id());
        }

        @Test
        @DisplayName("allows overriding both prices and recalculates utility")
        void overridesPrices() {
            ProductResponseDTO response = productService.createVariant(
                    new CreateVariantRequestDTO(SUPPLIER_ID, CATEGORY_ID, "1", "Roja", new BigDecimal("20.00"), new BigDecimal("50.00")));

            assertEquals(0, new BigDecimal("50.00").compareTo(response.currentSalePrice()));
            assertEquals(0, new BigDecimal("20.00").compareTo(response.currentCostPrice()));
            assertEquals(0, new BigDecimal("30.00").compareTo(response.utility()));
        }

        @Test
        @DisplayName("allows overriding only the cost")
        void overridesOnlyCost() {
            ProductResponseDTO response = productService.createVariant(
                    new CreateVariantRequestDTO(SUPPLIER_ID, CATEGORY_ID, "1", "Roja", new BigDecimal("12.00"), null));

            assertEquals(0, new BigDecimal("3.00").compareTo(response.utility()));
        }

        @Test
        @DisplayName("rejects an override that makes utility negative")
        void rejectsNegativeUtility() {
            assertThrows(IllegalProductException.class, () -> productService.createVariant(
                    new CreateVariantRequestDTO(SUPPLIER_ID, CATEGORY_ID, "1", "Roja", new BigDecimal("99.00"), null)));
            verify(productRepository, never()).save(any());
        }

        @Test
        @DisplayName("rejects a duplicated variant in the same supplier and code")
        void rejectsDuplicateVariant() {
            when(productRepository.existsBySupplierIdAndCategoryIdAndCodeAndVariantIgnoreCase(
                    SUPPLIER_ID, CATEGORY_ID, "01", "Roja")).thenReturn(true);

            assertThrows(ProductAlreadyExistsException.class, () -> productService.createVariant(
                    new CreateVariantRequestDTO(SUPPLIER_ID, CATEGORY_ID, "1", "Roja", null, null)));
        }

        @Test
        @DisplayName("duplicate check uses the normalized variant (trim and collapsed spaces)")
        void duplicateCheckUsesNormalizedVariant() {
            when(productRepository.existsBySupplierIdAndCategoryIdAndCodeAndVariantIgnoreCase(
                    SUPPLIER_ID, CATEGORY_ID, "01", "Rojo oscuro")).thenReturn(true);

            assertThrows(ProductAlreadyExistsException.class, () -> productService.createVariant(
                    new CreateVariantRequestDTO(SUPPLIER_ID, CATEGORY_ID, "1", "  Rojo    oscuro ", null, null)));
        }

        @Test
        @DisplayName("404 when the product group does not exist")
        void groupNotFound() {
            assertThrows(ProductNotFoundException.class, () -> productService.createVariant(
                    new CreateVariantRequestDTO(SUPPLIER_ID, CATEGORY_ID, "9", "Roja", null, null)));
        }

        @Test
        @DisplayName("records the initial price in history")
        void logsInitialPrice() {
            productService.createVariant(new CreateVariantRequestDTO(SUPPLIER_ID, CATEGORY_ID, "1", "Roja", null, null));

            verify(productPriceHistoryService).logInitialPrice(any(Product.class));
        }
    }

    @Nested
    @DisplayName("updatePrices")
    class UpdatePrices {

        private Product red;
        private Product blue;

        @BeforeEach
        void init() {
            red = product(11L, "01", "Roja", "15.00", "10.00", AcquisitionType.GYE_COMPRADA, supplier, category);
            blue = product(12L, "01", "Azul", "15.00", "10.00", AcquisitionType.GYE_COMPRADA, supplier, category);
            when(productRepository.findAllBySupplierIdAndCategoryIdAndCode(SUPPLIER_ID, CATEGORY_ID, "01"))
                    .thenReturn(new ArrayList<>(List.of(red, blue)));
            when(productRepository.findAllBySupplierIdAndCategoryIdAndCodeAndIdIn(eq(SUPPLIER_ID), eq(CATEGORY_ID), eq("01"), any()))
                    .thenAnswer(inv -> ((List<Long>) inv.getArgument(3)).contains(11L)
                            ? new ArrayList<>(List.of(red)) : new ArrayList<Product>());
        }

        private UpdateProductPricesRequestDTO request(List<Long> ids, String cost, String sale) {
            return new UpdateProductPricesRequestDTO(SUPPLIER_ID, CATEGORY_ID, "1", ids,
                    cost == null ? null : new BigDecimal(cost), sale == null ? null : new BigDecimal(sale));
        }

        @Test
        @DisplayName("without ids updates the whole group and recalculates utility")
        void updatesWholeGroup() {
            List<ProductResponseDTO> result = productService.updatePrices(request(null, "12.00", "30.00"));

            assertEquals(2, result.size());
            for (Product p : List.of(red, blue)) {
                assertEquals(0, new BigDecimal("12.00").compareTo(p.getCurrentCostPrice()));
                assertEquals(0, new BigDecimal("30.00").compareTo(p.getCurrentSalePrice()));
                assertEquals(0, new BigDecimal("18.00").compareTo(p.getUtility()));
            }
        }

        @Test
        @DisplayName("empty ids list is treated as the whole group")
        void emptyIdsMeansGroup() {
            assertEquals(2, productService.updatePrices(request(List.of(), null, "30.00")).size());
        }

        @Test
        @DisplayName("a group update shares one non-null batchId across all history rows")
        void groupSharesBatchId() {
            productService.updatePrices(request(null, null, "30.00"));

            ArgumentCaptor<UUID> batch = ArgumentCaptor.forClass(UUID.class);
            verify(productPriceHistoryService, times(2)).logPriceUpdate(any(), any(), any(), batch.capture());
            assertNotNull(batch.getAllValues().get(0));
            assertEquals(batch.getAllValues().get(0), batch.getAllValues().get(1));
        }

        @Test
        @DisplayName("a single-id update also gets a non-null batchId")
        void singleSkuHasBatchId() {
            productService.updatePrices(request(List.of(11L), null, "30.00"));

            ArgumentCaptor<UUID> batch = ArgumentCaptor.forClass(UUID.class);
            verify(productPriceHistoryService).logPriceUpdate(eq(red), any(), any(), batch.capture());
            assertNotNull(batch.getValue());
        }

        @Test
        @DisplayName("with ids only those products change")
        void onlySelectedIds() {
            productService.updatePrices(request(List.of(11L), null, "30.00"));

            assertEquals(0, new BigDecimal("30.00").compareTo(red.getCurrentSalePrice()));
            assertEquals(0, new BigDecimal("15.00").compareTo(blue.getCurrentSalePrice()));
        }

        @Test
        @DisplayName("changing only the cost keeps the sale price and recalculates utility")
        void onlyCost() {
            productService.updatePrices(request(null, "5.00", null));

            assertEquals(0, new BigDecimal("15.00").compareTo(red.getCurrentSalePrice()));
            assertEquals(0, new BigDecimal("10.00").compareTo(red.getUtility()));
        }

        @Test
        @DisplayName("changing only the sale price keeps the cost and recalculates utility")
        void onlySale() {
            productService.updatePrices(request(null, null, "25.00"));

            assertEquals(0, new BigDecimal("10.00").compareTo(red.getCurrentCostPrice()));
            assertEquals(0, new BigDecimal("15.00").compareTo(red.getUtility()));
        }

        @Test
        @DisplayName("history keeps the previous and new values")
        void historyHasOldValues() {
            productService.updatePrices(request(List.of(11L), "12.00", "30.00"));

            verify(productPriceHistoryService).logPriceUpdate(eq(red),
                    eq(new BigDecimal("15.00")), eq(new BigDecimal("10.00")), any());
        }

        @Test
        @DisplayName("utility 0 (sale == cost) is valid")
        void zeroUtilityAllowed() {
            assertDoesNotThrow(() -> productService.updatePrices(request(null, "15.00", null)));
            assertEquals(0, BigDecimal.ZERO.compareTo(red.getUtility()));
        }

        @Test
        @DisplayName("negative utility is rejected and nothing is logged")
        void negativeUtilityRejected() {
            assertThrows(IllegalProductException.class, () -> productService.updatePrices(request(null, "99.00", null)));
            verify(productPriceHistoryService, never()).logPriceUpdate(any(), any(), any(), any());
        }

        @Test
        @DisplayName("unchanged prices produce no history")
        void unchangedPricesNoHistory() {
            productService.updatePrices(request(null, "10.00", "15.00"));

            verify(productPriceHistoryService, never()).logPriceUpdate(any(), any(), any(), any());
        }

        @Test
        @DisplayName("unknown code without ids answers 404, not NPE")
        void unknownCodeWithoutIds() {
            when(productRepository.findAllBySupplierIdAndCategoryIdAndCode(SUPPLIER_ID, CATEGORY_ID, "09"))
                    .thenReturn(List.of());

            assertThrows(ProductNotFoundException.class, () -> productService.updatePrices(
                    new UpdateProductPricesRequestDTO(SUPPLIER_ID, CATEGORY_ID, "9", null, null, new BigDecimal("1"))));
        }

        @Test
        @DisplayName("ids that do not belong to the group are rejected")
        void invalidIds() {
            when(productRepository.findAllBySupplierIdAndCategoryIdAndCodeAndIdIn(eq(SUPPLIER_ID), eq(CATEGORY_ID), eq("01"), any()))
                    .thenReturn(List.of(red));

            assertThrows(InvalidProductIdsException.class,
                    () -> productService.updatePrices(request(List.of(11L, 999999L), null, "30.00")));
        }

        @Test
        @DisplayName("unknown ids answer 404")
        void unknownIds() {
            assertThrows(ProductNotFoundException.class,
                    () -> productService.updatePrices(request(List.of(999999L), null, "30.00")));
        }
    }

    @Nested
    @DisplayName("updateProductGroup")
    class UpdateProductGroup {

        private Product red;
        private Product blue;

        @BeforeEach
        void init() {
            red = product(11L, "01", "Roja", "15.00", "10.00", AcquisitionType.GYE_COMPRADA, supplier, category);
            blue = product(12L, "01", "Azul", "20.00", "10.00", AcquisitionType.GYE_CONSIGNACION, supplier, category);
            when(productRepository.findAllBySupplierIdAndCategoryIdAndCode(SUPPLIER_ID, CATEGORY_ID, "01"))
                    .thenReturn(List.of(red, blue));
        }

        @Test
        @DisplayName("updates name for every product of the group and keeps variant and prices")
        void updatesNameKeepsVariantAndPrices() {
            productService.updateProductGroup(SUPPLIER_ID, CATEGORY_ID, "1",
                    new UpdateProductRequestDTO(null, null, " Bandera Nueva ", AcquisitionType.GYE_COMPRADA, CATEGORY_ID));

            assertEquals("Bandera Nueva", red.getName());
            assertEquals("Bandera Nueva", blue.getName());
            assertEquals("Roja", red.getVariant());
            assertEquals("Azul", blue.getVariant());
            assertEquals(0, new BigDecimal("20.00").compareTo(blue.getCurrentSalePrice()));
        }

        @Test
        @DisplayName("changes the code of the whole group")
        void changesCode() {
            productService.updateProductGroup(SUPPLIER_ID, CATEGORY_ID, "1",
                    new UpdateProductRequestDTO("8", null, "Bandera", AcquisitionType.GYE_COMPRADA, CATEGORY_ID));

            assertEquals("08", red.getCode());
            assertEquals("08", blue.getCode());
        }

        @Test
        @DisplayName("rejects a new code that is already used by the supplier")
        void rejectsExistingCode() {
            when(productRepository.existsBySupplierIdAndCategoryIdAndCode(SUPPLIER_ID, CATEGORY_ID, "08")).thenReturn(true);

            assertThrows(ProductAlreadyExistsException.class, () -> productService.updateProductGroup(SUPPLIER_ID, CATEGORY_ID, "1",
                    new UpdateProductRequestDTO("8", null, "Bandera", AcquisitionType.GYE_COMPRADA, CATEGORY_ID)));
        }

        @Test
        @DisplayName("same code in the request is not a conflict")
        void sameCodeNotConflict() {
            when(productRepository.existsBySupplierIdAndCategoryIdAndCode(SUPPLIER_ID, CATEGORY_ID, "01")).thenReturn(true);

            assertDoesNotThrow(() -> productService.updateProductGroup(SUPPLIER_ID, CATEGORY_ID, "1",
                    new UpdateProductRequestDTO("01", null, "Bandera", AcquisitionType.GYE_COMPRADA, CATEGORY_ID)));
        }

        @Test
        @DisplayName("a quitoCode is rejected when the supplier is not Quito")
        void quitoCodeWithOtherSupplierIsRejected() {
            assertThrows(InvalidQuitoModalityException.class, () -> productService.updateProductGroup(
                    SUPPLIER_ID, CATEGORY_ID, "1",
                    new UpdateProductRequestDTO(null, " Q-5 ", "Bandera", null, CATEGORY_ID)));
        }

        @Test
        @DisplayName("a Quito supplier group keeps QUITO and takes the new Quito code")
        void quitoGroupKeepsQuito() {
            Supplier quito = supplier(QUITO_SUPPLIER_ID, QUITO_SUPPLIER_CODE);
            Product a = product(21L, "01", "Roja", "15.00", "10.00", AcquisitionType.QUITO, quito, category);
            when(productRepository.findAllBySupplierIdAndCategoryIdAndCode(QUITO_SUPPLIER_ID, CATEGORY_ID, "01"))
                    .thenReturn(List.of(a));

            productService.updateProductGroup(QUITO_SUPPLIER_ID, CATEGORY_ID, "1",
                    new UpdateProductRequestDTO(null, " Q-5 ", "Bandera", null, CATEGORY_ID));

            assertEquals(AcquisitionType.QUITO, a.getAcquisitionType());
            assertEquals("Q-5", a.getQuitoCode());
        }

        @Test
        @DisplayName("a Quito supplier group cannot lose its Quito code")
        void quitoGroupWithoutQuitoCodeIsRejected() {
            Supplier quito = supplier(QUITO_SUPPLIER_ID, QUITO_SUPPLIER_CODE);
            Product a = product(21L, "01", "Roja", "15.00", "10.00", AcquisitionType.QUITO, quito, category);
            when(productRepository.findAllBySupplierIdAndCategoryIdAndCode(QUITO_SUPPLIER_ID, CATEGORY_ID, "01"))
                    .thenReturn(List.of(a));

            assertThrows(InvalidQuitoModalityException.class, () -> productService.updateProductGroup(
                    QUITO_SUPPLIER_ID, CATEGORY_ID, "1",
                    new UpdateProductRequestDTO(null, null, "Bandera", AcquisitionType.GYE_COMPRADA, CATEGORY_ID)));
        }

        @Test
        @DisplayName("an article of a non-Quito supplier leaves QUITO when a GYE type is sent")
        void quitoToGyeAllowed() {
            red.setAcquisitionType(AcquisitionType.QUITO);
            red.setQuitoCode("Q-1");

            productService.updateProductGroup(SUPPLIER_ID, CATEGORY_ID, "1",
                    new UpdateProductRequestDTO(null, null, "Bandera", AcquisitionType.GYE_COMPRADA, CATEGORY_ID));

            assertEquals(AcquisitionType.GYE_COMPRADA, red.getAcquisitionType());
            assertNull(red.getQuitoCode());
        }

        @Test
        @DisplayName("same category is not looked up again")
        void sameCategoryKeepsAssociation() {
            productService.updateProductGroup(SUPPLIER_ID, CATEGORY_ID, "1",
                    new UpdateProductRequestDTO(null, null, "Bandera", AcquisitionType.GYE_COMPRADA, CATEGORY_ID));

            verify(categoryRepository, never()).findById(99L);
            assertSame(category, red.getCategory());
        }

        @Test
        @DisplayName("a different category moves the whole group")
        void changesCategory() {
            Category other = category(99L, "09");
            when(categoryRepository.findById(99L)).thenReturn(Optional.of(other));

            productService.updateProductGroup(SUPPLIER_ID, CATEGORY_ID, "1",
                    new UpdateProductRequestDTO(null, null, "Bandera", AcquisitionType.GYE_COMPRADA, 99L));

            assertSame(other, red.getCategory());
            assertSame(other, blue.getCategory());
        }

        @Test
        @DisplayName("a category change gives the group the first free number of the new category and warns")
        void categoryChangeReassignsNumber() {
            Category other = category(99L, "09");
            when(categoryRepository.findById(99L)).thenReturn(Optional.of(other));
            when(productRepository.findCodesBySupplierIdAndCategoryId(SUPPLIER_ID, 99L))
                    .thenReturn(List.of("01", "02", "04"));

            List<ProductResponseDTO> result = productService.updateProductGroup(SUPPLIER_ID, CATEGORY_ID, "1",
                    new UpdateProductRequestDTO(null, null, "Bandera", AcquisitionType.GYE_COMPRADA, 99L));

            assertEquals("03", red.getCode());
            assertEquals("03", blue.getCode());
            assertEquals("210903", result.getFirst().fullCode());
            assertNotNull(result.getFirst().warning());
            assertTrue(result.getFirst().warning().contains("210301"));
            assertTrue(result.getFirst().warning().contains("210903"));
        }

        @Test
        @DisplayName("a category change respects the requested number when it is free in the new category")
        void categoryChangeRespectsFreeRequestedNumber() {
            Category other = category(99L, "09");
            when(categoryRepository.findById(99L)).thenReturn(Optional.of(other));
            when(productRepository.findCodesBySupplierIdAndCategoryId(SUPPLIER_ID, 99L)).thenReturn(List.of("01"));

            productService.updateProductGroup(SUPPLIER_ID, CATEGORY_ID, "1",
                    new UpdateProductRequestDTO("7", null, "Bandera", AcquisitionType.GYE_COMPRADA, 99L));

            assertEquals("07", red.getCode());
        }

        @Test
        @DisplayName("without a category change there is no warning and the full code is exposed")
        void noWarningWithoutCategoryChange() {
            List<ProductResponseDTO> result = productService.updateProductGroup(SUPPLIER_ID, CATEGORY_ID, "1",
                    new UpdateProductRequestDTO(null, null, "Bandera", AcquisitionType.GYE_COMPRADA, CATEGORY_ID));

            assertNull(result.getFirst().warning());
            assertEquals("210301", result.getFirst().fullCode());
        }

        @Test
        @DisplayName("404 when the group does not exist")
        void groupNotFound() {
            assertThrows(ProductNotFoundException.class, () -> productService.updateProductGroup(SUPPLIER_ID, CATEGORY_ID, "9",
                    new UpdateProductRequestDTO(null, null, "Bandera", AcquisitionType.GYE_COMPRADA, CATEGORY_ID)));
        }
    }

    @Nested
    @DisplayName("updateVariantLabel")
    class UpdateVariantLabel {

        private Product red;

        @BeforeEach
        void init() {
            red = product(11L, "01", "Roja", "15.00", "10.00", AcquisitionType.GYE_COMPRADA, supplier, category);
            when(productRepository.findByIdWithDetails(11L)).thenReturn(Optional.of(red));
        }

        @Test
        @DisplayName("renames the variant")
        void renames() {
            ProductResponseDTO response = productService.updateVariantLabel(11L, "Verde");

            assertEquals("Verde", response.variant());
            assertEquals("Verde", red.getVariant());
        }

        @Test
        @DisplayName("normalizes the new label (trim and collapsed spaces)")
        void normalizes() {
            productService.updateVariantLabel(11L, "  Verde    claro ");

            assertEquals("Verde claro", red.getVariant());
        }

        @Test
        @DisplayName("rejects a label already used in the same supplier and code")
        void rejectsDuplicate() {
            when(productRepository.existsBySupplierIdAndCategoryIdAndCodeAndVariantIgnoreCase(
                    SUPPLIER_ID, CATEGORY_ID, "01", "Azul")).thenReturn(true);

            assertThrows(ProductAlreadyExistsException.class, () -> productService.updateVariantLabel(11L, "Azul"));
            assertEquals("Roja", red.getVariant());
        }

        @Test
        @DisplayName("duplicate check uses the normalized label")
        void duplicateUsesNormalized() {
            when(productRepository.existsBySupplierIdAndCategoryIdAndCodeAndVariantIgnoreCase(
                    SUPPLIER_ID, CATEGORY_ID, "01", "Azul claro")).thenReturn(true);

            assertThrows(ProductAlreadyExistsException.class,
                    () -> productService.updateVariantLabel(11L, " Azul   claro "));
        }

        @Test
        @DisplayName("changing only the case of its own label is allowed")
        void sameLabelDifferentCase() {
            when(productRepository.existsBySupplierIdAndCategoryIdAndCodeAndVariantIgnoreCase(
                    SUPPLIER_ID, CATEGORY_ID, "01", "roja")).thenReturn(true);

            assertDoesNotThrow(() -> productService.updateVariantLabel(11L, "roja"));
            assertEquals("roja", red.getVariant());
        }

        @Test
        @DisplayName("404 when the id does not exist")
        void skuNotFound() {
            when(productRepository.findByIdWithDetails(999999L)).thenReturn(Optional.empty());

            assertThrows(ProductNotFoundException.class, () -> productService.updateVariantLabel(999999L, "Verde"));
        }
    }

    @Nested
    @DisplayName("queries")
    class Queries {

        @Test
        @DisplayName("getProductById maps the product")
        void getById() {
            Product p = baseProduct("01", null, AcquisitionType.GYE_COMPRADA);
            when(productRepository.findByIdWithDetails(10L)).thenReturn(Optional.of(p));

            assertEquals(10L, productService.getProductById(10L).id());
        }

        @Test
        @DisplayName("getProductById answers 404 when missing")
        void getByIdMissing() {
            when(productRepository.findByIdWithDetails(10L)).thenReturn(Optional.empty());

            assertThrows(ProductNotFoundException.class, () -> productService.getProductById(10L));
        }

        @Test
        @DisplayName("getAllProducts and getProductsBySupplierId map every product")
        void lists() {
            Product p = baseProduct("01", null, AcquisitionType.GYE_COMPRADA);
            when(productRepository.findAllWithDetails()).thenReturn(List.of(p));
            when(productRepository.findAllBySupplierIdWithDetails(SUPPLIER_ID)).thenReturn(List.of(p, p));

            assertEquals(1, productService.getAllProducts().size());
            assertEquals(2, productService.getProductsBySupplierId(SUPPLIER_ID).size());
        }
    }
}
