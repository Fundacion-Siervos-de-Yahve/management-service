package org.fundacionsiervos.management.product.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.category.component.CategoryCodeFormatter;
import org.fundacionsiervos.management.common.code.CodeGenerator;
import org.fundacionsiervos.management.product.dto.ProductRequestDTO;
import org.fundacionsiervos.management.product.dto.ProductResponseDTO;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.ProductAlreadyExistsException;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.supplier.entity.SupplierCategory;
import org.fundacionsiervos.management.supplier.service.SupplierCategoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository productRepository;
    private final CategoryCodeFormatter categoryCodeFormatter;
    private final CodeGenerator codeGenerator;
    private final SupplierCategoryService supplierCategoryService;
    private final ProductPriceHistoryService productPriceHistoryService;

    private final String FORMAT = "%06d";
    private final Long minNextCode = 1L;

    @Transactional
    public ProductResponseDTO createProduct(ProductRequestDTO request) {
        log.info("Starting product creation: name='{}', supplierId={}, categoryId={}",
                request.name(), request.supplierId(), request.categoryId());

        SupplierCategory supplierCategory = resolveSupplierCategory(request.supplierId(), request.categoryId());
        String finalCode = resolveAndValidateProductCode(request, supplierCategory);
        String generatedSku = generateSequentialSku();
        AcquisitionType resolvedAcquisitionType = resolveAcquisitionType(request);
        BigDecimal utility = calculateUtility(request.salePrice(), request.costPrice());

        Product product = Product.builder()
                .code(finalCode)
                .quitoCode(request.hasQuitoCode() ? request.quitoCode().trim() : null)
                .sku(generatedSku)
                .name(request.name().trim())
                .variant(normalizeVariant(request.variant()))
                .currentCostPrice(request.costPrice())
                .currentSalePrice(request.salePrice())
                .utility(utility)
                .acquisitionType(resolvedAcquisitionType)
                .supplierCategory(supplierCategory)
                .build();

        Product savedProduct = productRepository.save(product);
        log.info("Product saved successfully: id={}, sku='{}', code='{}', supplierCategoryCode='{}'",
                savedProduct.getId(), savedProduct.getSku(), savedProduct.getCode(), supplierCategory.getSupplierCategoryCode());

        productPriceHistoryService.logInitialPrice(savedProduct);

        return ProductResponseDTO.from(savedProduct);
    }

    @Transactional(readOnly = true)
    public List<ProductResponseDTO> getAllProducts() {
        return productRepository.findAllWithDetails()
                .stream()
                .map(ProductResponseDTO::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponseDTO getProductById(Long id) {
        Product product = productRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
        return ProductResponseDTO.from(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponseDTO> getProductsBySupplierId(Long supplierId) {
        return productRepository.findAllBySupplierIdWithDetails(supplierId)
                .stream()
                .map(ProductResponseDTO::from)
                .toList();
    }


    private SupplierCategory resolveSupplierCategory(Long supplierId, Long categoryId) {
        return supplierCategoryService.findOrCreate(supplierId, categoryId);
    }

    private String resolveAndValidateProductCode(ProductRequestDTO request, SupplierCategory supplierCategory) {
        Long supplierId = supplierCategory.getSupplier().getId();

        if (request.hasProductCode()) {
            String formattedCode = categoryCodeFormatter.format(Integer.valueOf(request.code()));

            if (productRepository.existsBySupplierCategorySupplierIdAndCode(supplierId, formattedCode)) {
                log.warn("Attempt to create a duplicate product: code='{}' already exists for providerId={}",
                        formattedCode, supplierId);
                throw new ProductAlreadyExistsException(formattedCode);
            }
            return formattedCode;
        }

        int nextCodeNumber = getNextProductCodeForSupplier(supplierId);
        return codeGenerator.generate(
                null,
                nextCodeNumber,
                code -> productRepository.existsBySupplierCategorySupplierIdAndCode(supplierId, code),
                categoryCodeFormatter
        );
    }

    private int getNextProductCodeForSupplier(Long supplierId) {
        Integer maxNumericCode = productRepository.findMaxNumericCodeBySupplierId(supplierId);
        return maxNumericCode == null ? 1 : maxNumericCode + 1;
    }

    private String generateSequentialSku() {
        Long maxId = productRepository.findMaxId();
        long nextSequence = (maxId == null) ? minNextCode : maxId + minNextCode;
        return String.format(FORMAT, nextSequence);
    }

    private AcquisitionType resolveAcquisitionType(ProductRequestDTO request) {
        return request.hasQuitoCode()
                ? AcquisitionType.QUITO
                : request.acquisitionType();
    }

    private BigDecimal calculateUtility(BigDecimal salePrice, BigDecimal costPrice) {
        return salePrice.subtract(costPrice);
    }

    private String normalizeVariant(String variant) {
        return (variant != null && !variant.isBlank()) ? variant.trim() : null;
    }
}
