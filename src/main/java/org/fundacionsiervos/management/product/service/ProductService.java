package org.fundacionsiervos.management.product.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.category.component.CategoryCodeFormatter;
import org.fundacionsiervos.management.common.code.CodeGenerator;
import org.fundacionsiervos.management.product.dto.ProductRequestDTO;
import org.fundacionsiervos.management.product.dto.ProductResponseDTO;
import org.fundacionsiervos.management.product.dto.UpdateProductPricesRequestDTO;
import org.fundacionsiervos.management.product.dto.UpdateProductRequestDTO;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.IllegalProductException;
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

    @Transactional
    public List<ProductResponseDTO> updatePrices(UpdateProductPricesRequestDTO request) {
        List<Product> targets = (request.skus() == null || request.skus().isEmpty())
                ? productRepository.findAllBySupplierCategorySupplierIdAndCode(request.supplierId(), request.productCode())
                : productRepository.findAllBySkuIn(request.skus());

        if (targets.isEmpty()) {
            throw new ProductNotFoundException(request.productCode());
        }

        Long batchId = targets.size() > 1 ? System.currentTimeMillis() : null;

        for (Product product : targets) {
            BigDecimal oldSalePrice = product.getCurrentSalePrice();
            BigDecimal oldCostPrice = product.getCurrentCostPrice();

            BigDecimal finalCostPrice = (request.newCostPrice() != null) ? request.newCostPrice() : oldCostPrice;
            BigDecimal finalSalePrice = (request.newSalePrice() != null) ? request.newSalePrice() : oldSalePrice;

            BigDecimal newUtility = finalSalePrice.subtract(finalCostPrice);
            if (newUtility.compareTo(BigDecimal.ZERO) < 0) {
                log.warn("Update rejected due to negative utility for sku='{}': cost={}, sale={}, utility={}",
                        product.getSku(), finalCostPrice, finalSalePrice, newUtility);
                throw new IllegalProductException(
                        finalSalePrice,
                        finalCostPrice,
                        product.getSku()
                );
            }

            if (finalCostPrice.compareTo(oldCostPrice) == 0 && finalSalePrice.compareTo(oldSalePrice) == 0) {
                continue;
            }

            product.setCurrentCostPrice(finalCostPrice);
            product.setCurrentSalePrice(finalSalePrice);
            product.setUtility(newUtility);

            productPriceHistoryService.logPriceUpdate(product, oldSalePrice, oldCostPrice, batchId);
        }

        return targets.stream().map(ProductResponseDTO::from).toList();
    }

    @Transactional
    public ProductResponseDTO updateProduct(Long id, UpdateProductRequestDTO request) {
        log.info("Starting product update id={}", id);

        Product product = productRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ProductNotFoundException(id));

        Long currentSupplierId = product.getSupplierCategory().getSupplier().getId();

        if (request.hasCode()) {
            String formattedNewCode = categoryCodeFormatter.format(Integer.valueOf(request.code().trim()));

            if (!product.getCode().equalsIgnoreCase(formattedNewCode)) {
                if (productRepository.existsBySupplierCategorySupplierIdAndCode(currentSupplierId, formattedNewCode)) {
                    log.warn("Conflict when updating code: code='{}' already exists in supplierId={}",
                            formattedNewCode, currentSupplierId);
                    throw new ProductAlreadyExistsException(formattedNewCode);
                }
                log.info("Updating product code id={}: '{}' -> '{}'", id, product.getCode(), formattedNewCode);
                product.setCode(formattedNewCode);
            }
        }

        Long currentCategoryId = product.getSupplierCategory().getCategory().getId();
        if (!currentCategoryId.equals(request.categoryId())) {
            SupplierCategory newSupplierCategory = supplierCategoryService.findOrCreate(
                    currentSupplierId,
                    request.categoryId()
            );
            log.info("Changing product category id={}: categoryId {} -> {} (new supplierCategoryCode='{}')",
                    id, currentCategoryId, request.categoryId(), newSupplierCategory.getSupplierCategoryCode());
            product.setSupplierCategory(newSupplierCategory);
        }

        AcquisitionType resolvedType = request.hasQuitoCode()
                ? AcquisitionType.QUITO
                : request.acquisitionType();

        product.setQuitoCode(request.hasQuitoCode() ? request.quitoCode().trim() : null);
        product.setName(request.name().trim());
        product.setVariant(normalizeVariant(request.variant()));
        product.setAcquisitionType(resolvedType);

        log.info("Product id={} updated successfully", id);
        return ProductResponseDTO.from(product);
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
