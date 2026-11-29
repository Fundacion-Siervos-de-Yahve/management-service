package org.fundacionsiervos.management.product.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.category.component.CategoryCodeFormatter;
import org.fundacionsiervos.management.common.code.CodeGenerator;
import org.fundacionsiervos.management.product.dto.*;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.IllegalProductException;
import org.fundacionsiervos.management.product.exception.InvalidSkuSupplierException;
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
        String formattedCode = categoryCodeFormatter.format(Integer.valueOf(request.productCode().trim()));
        boolean isSpecificSkus = request.skus() != null && !request.skus().isEmpty();

        List<Product> targets = isSpecificSkus
                ? productRepository.findAllBySupplierIdAndCodeAndSkuIn(request.supplierId(), formattedCode, request.skus())
                : productRepository.findAllBySupplierCategorySupplierIdAndCode(request.supplierId(), formattedCode);

        if (targets.isEmpty()) {
            throw new ProductNotFoundException(formattedCode, String.valueOf(request.skus()));
        }

        if (isSpecificSkus && targets.size() != request.skus().stream().distinct().count()) {
            log.warn("Some SKUs do not belong to supplierId={} and code='{}': skus={}",
                    request.supplierId(), formattedCode, request.skus());
            throw new InvalidSkuSupplierException();
        }

        Long batchId = System.currentTimeMillis();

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
    public List<ProductResponseDTO> updateProductGroup(Long supplierId, String productId, UpdateProductRequestDTO request) {
        String currentCode = categoryCodeFormatter.format(Integer.valueOf(productId.trim()));
        List<Product> siblings = productRepository.findAllBySupplierCategorySupplierIdAndCode(supplierId, currentCode);

        if (siblings.isEmpty()) {
            throw new ProductNotFoundException(currentCode, supplierId);
        }

        Product sample = siblings.getFirst();

        String finalCode = currentCode;
        if (request.hasCode()) {
            String formattedNewCode = categoryCodeFormatter.format(Integer.valueOf(request.code().trim()));
            if (!currentCode.equalsIgnoreCase(formattedNewCode)) {
                if (productRepository.existsBySupplierCategorySupplierIdAndCode(supplierId, formattedNewCode)) {
                    throw new ProductAlreadyExistsException(formattedNewCode);
                }
                finalCode = formattedNewCode;
            }
        }

        SupplierCategory finalSupplierCategory = sample.getSupplierCategory();
        if (finalSupplierCategory == null
                || !finalSupplierCategory.getCategory().getId().equals(request.categoryId())) {
            finalSupplierCategory = supplierCategoryService.findOrCreate(supplierId, request.categoryId());
        }

        AcquisitionType resolvedType = request.hasQuitoCode()
                ? AcquisitionType.QUITO
                : request.acquisitionType();
        String resolvedQuitoCode = request.hasQuitoCode() ? request.quitoCode().trim() : null;
        String resolvedName = request.name().trim();

        for (Product sibling : siblings) {
            sibling.setCode(finalCode);
            sibling.setQuitoCode(resolvedQuitoCode);
            sibling.setName(resolvedName);
            sibling.setAcquisitionType(resolvedType);
            sibling.setSupplierCategory(finalSupplierCategory);
        }

        log.info("Updated {} records for product code='{}' (supplierId={})", siblings.size(), finalCode, supplierId);
        return siblings.stream().map(ProductResponseDTO::from).toList();
    }

    @Transactional
    public ProductResponseDTO updateVariantLabel(String sku, String newVariant) {
        Product product = productRepository.findBySkuWithDetails(sku.trim())
                .orElseThrow(() -> new ProductNotFoundException(sku));

        Long supplierId = product.getSupplier().getId();
        String cleanVariant = normalizeVariant(newVariant);

        if (!cleanVariant.equalsIgnoreCase(product.getVariant())
                && productRepository.existsBySupplierCategorySupplierIdAndCodeAndVariantIgnoreCase(
                supplierId, product.getCode(), cleanVariant)) {
            throw new ProductAlreadyExistsException(cleanVariant, product.getCode());
        }

        log.info("Updating variant label for SKU '{}': '{}' -> '{}'", sku, product.getVariant(), cleanVariant);
        product.setVariant(cleanVariant);

        return ProductResponseDTO.from(product);
    }

    @Transactional
    public ProductResponseDTO createVariant(CreateVariantRequestDTO request) {
        String formattedCode = categoryCodeFormatter.format(Integer.valueOf(request.productCode().trim()));
        String cleanVariant = normalizeVariant(request.variant());

        log.info("Creating variant '{}' for supplierId={}, productCode='{}'",
                cleanVariant, request.supplierId(), formattedCode);

        List<Product> siblings = productRepository.findAllBySupplierCategorySupplierIdAndCode(
                request.supplierId(),
                formattedCode
        );

        if (siblings.isEmpty()) {
            throw new ProductNotFoundException(
                    formattedCode,
                    request.supplierId()
            );
        }

        if (productRepository.existsBySupplierCategorySupplierIdAndCodeAndVariantIgnoreCase(
                request.supplierId(), formattedCode, cleanVariant)) {
            throw new ProductAlreadyExistsException(
                    cleanVariant,
                    formattedCode
            );
        }

        Product template = siblings.getFirst();

        BigDecimal finalCostPrice = (request.costPrice() != null)
                ? request.costPrice()
                : template.getCurrentCostPrice();
        BigDecimal finalSalePrice = (request.salePrice() != null)
                ? request.salePrice()
                : template.getCurrentSalePrice();

        BigDecimal utility = finalSalePrice.subtract(finalCostPrice);
        if (utility.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalProductException(
                    finalSalePrice,
                    finalCostPrice
            );
        }

        String generatedSku = generateSequentialSku();

        Product newVariant = Product.builder()
                .code(template.getCode())
                .quitoCode(template.getQuitoCode())
                .sku(generatedSku)
                .name(template.getName())
                .variant(cleanVariant)
                .currentCostPrice(finalCostPrice)
                .currentSalePrice(finalSalePrice)
                .utility(utility)
                .acquisitionType(template.getAcquisitionType())
                .supplierCategory(template.getSupplierCategory())
                .build();

        Product savedVariant = productRepository.save(newVariant);
        productPriceHistoryService.logInitialPrice(savedVariant);

        log.info("Variant successfully created: id={}, sku='{}', code='{}', variant='{}'",
                savedVariant.getId(), savedVariant.getSku(), savedVariant.getCode(), savedVariant.getVariant());

        return ProductResponseDTO.from(savedVariant);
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
        return (variant != null && !variant.isBlank()) ? variant.trim().replaceAll("\\s+", " ") : null;
    }
}
