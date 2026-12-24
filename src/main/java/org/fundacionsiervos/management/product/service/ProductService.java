package org.fundacionsiervos.management.product.service;

import org.fundacionsiervos.management.change.service.Snapshots;
import org.fundacionsiervos.management.change.service.ChangeLogger;
import org.fundacionsiervos.management.change.entity.ChangedEntity;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.category.component.CategoryCodeFormatter;
import org.fundacionsiervos.management.common.code.CodeGenerator;
import org.fundacionsiervos.management.common.code.ProductCodes;
import org.fundacionsiervos.management.common.text.NameNormalizer;
import org.fundacionsiervos.management.product.dto.*;
import org.fundacionsiervos.management.product.entity.AcquisitionType;
import org.fundacionsiervos.management.product.entity.Product;
import org.fundacionsiervos.management.product.exception.IllegalProductException;
import org.fundacionsiervos.management.product.exception.InvalidQuitoModalityException;
import org.fundacionsiervos.management.product.exception.ProductNameAlreadyExistsException;
import org.fundacionsiervos.management.product.exception.InvalidProductIdsException;
import org.fundacionsiervos.management.product.exception.ProductAlreadyExistsException;
import org.fundacionsiervos.management.product.exception.ProductNotFoundException;
import org.fundacionsiervos.management.product.repository.ProductRepository;
import org.fundacionsiervos.management.category.entity.Category;
import org.fundacionsiervos.management.category.exception.CategoryNotFoundException;
import org.fundacionsiervos.management.category.repository.CategoryRepository;
import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.fundacionsiervos.management.supplier.exception.SupplierNotFoundException;
import org.fundacionsiervos.management.supplier.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;
import java.util.UUID;

import static org.fundacionsiervos.management.common.GlobalConstants.LIKE_ESCAPE_CHAR;
import static org.fundacionsiervos.management.common.GlobalConstants.PRODUCT_CATEGORY_CHANGE_WARNING;
import static org.fundacionsiervos.management.common.GlobalConstants.QUITO_SUPPLIER_CODE;

@Slf4j
@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository productRepository;
    private final CategoryCodeFormatter categoryCodeFormatter;
    private final CodeGenerator codeGenerator;
    private final SupplierRepository supplierRepository;
    private final CategoryRepository categoryRepository;
    private final ProductPriceHistoryService productPriceHistoryService;
    private final ChangeLogger changeLogger;

    @Transactional
    public ProductResponseDTO createProduct(ProductRequestDTO request) {
        log.info("Starting product creation: name='{}', supplierId={}, categoryId={}",
                request.name(), request.supplierId(), request.categoryId());

        Supplier supplier = findSupplier(request.supplierId());
        Category category = findCategory(request.categoryId());
        assertNameAvailable(supplier.getId(), request.name(), List.of());
        String finalCode = resolveAndValidateProductCode(request, supplier.getId(), category.getId());
        AcquisitionType resolvedAcquisitionType = resolveAcquisitionType(request);
        assertQuitoModalityRule(supplier, resolvedAcquisitionType);
        BigDecimal utility = calculateUtility(request.salePrice(), request.costPrice());

        Product product = Product.builder()
                .code(finalCode)
                .quitoCode(request.hasQuitoCode() ? request.quitoCode().trim() : null)
                .name(request.name().trim())
                .variant(normalizeVariant(request.variant()))
                .currentCostPrice(request.costPrice())
                .currentSalePrice(request.salePrice())
                .utility(utility)
                .acquisitionType(resolvedAcquisitionType)
                .supplier(supplier)
                .category(category)
                .build();

        Product savedProduct = productRepository.save(product);
        log.info("Product saved successfully: id={}, code='{}', supplierId={}",
                savedProduct.getId(), savedProduct.getCode(), supplier.getId());

        productPriceHistoryService.logInitialPrice(savedProduct);
        changeLogger.created(ChangedEntity.PRODUCT, savedProduct.getId(), label(savedProduct));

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

    /** Searches by name (contains, ignoring case and accents), optionally within one supplier. */
    @Transactional(readOnly = true)
    public List<ProductResponseDTO> searchProducts(String name, Long supplierId) {
        String escaped = name.trim()
                .replace(String.valueOf(LIKE_ESCAPE_CHAR), LIKE_ESCAPE_CHAR + String.valueOf(LIKE_ESCAPE_CHAR))
                .replace("%", LIKE_ESCAPE_CHAR + "%")
                .replace("_", LIKE_ESCAPE_CHAR + "_");
        return productRepository.searchByName(supplierId, "%" + escaped + "%")
                .stream()
                .map(ProductResponseDTO::from)
                .toList();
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
        String formattedCode = categoryCodeFormatter.format(categoryCodeFormatter.parseNumber(request.productCode()));
        boolean isSpecificIds = request.ids() != null && !request.ids().isEmpty();

        List<Product> targets = isSpecificIds
                ? productRepository.findAllBySupplierIdAndCategoryIdAndCodeAndIdIn(
                        request.supplierId(), request.categoryId(), formattedCode, request.ids())
                : productRepository.findAllBySupplierIdAndCategoryIdAndCode(
                        request.supplierId(), request.categoryId(), formattedCode);

        if (targets.isEmpty()) {
            throw new ProductNotFoundException(formattedCode, String.valueOf(request.ids()));
        }

        if (isSpecificIds && targets.size() != request.ids().stream().distinct().count()) {
            log.warn("Some products do not belong to supplierId={} and code='{}': ids={}",
                    request.supplierId(), formattedCode, request.ids());
            throw new InvalidProductIdsException();
        }

        UUID batchId = UUID.randomUUID();

        for (Product product : targets) {
            applyPriceChange(product, request.newCostPrice(), request.newSalePrice(), batchId);
        }

        return targets.stream().map(ProductResponseDTO::from).toList();
    }


    /** Applies new prices (null keeps the current one) to one product, logging history when something changes. */
    @Transactional
    public void applyPriceChange(Product product, BigDecimal newCostPrice, BigDecimal newSalePrice, UUID batchId) {
        BigDecimal oldSalePrice = product.getCurrentSalePrice();
        BigDecimal oldCostPrice = product.getCurrentCostPrice();

        BigDecimal finalCostPrice = (newCostPrice != null) ? newCostPrice : oldCostPrice;
        BigDecimal finalSalePrice = (newSalePrice != null) ? newSalePrice : oldSalePrice;

        BigDecimal newUtility = finalSalePrice.subtract(finalCostPrice);
        if (newUtility.compareTo(BigDecimal.ZERO) < 0) {
            log.warn("Update rejected due to negative utility for id={}: cost={}, sale={}, utility={}",
                    product.getId(), finalCostPrice, finalSalePrice, newUtility);
            throw new IllegalProductException(finalSalePrice, finalCostPrice, product.getId());
        }

        if (finalCostPrice.compareTo(oldCostPrice) == 0 && finalSalePrice.compareTo(oldSalePrice) == 0) {
            return;
        }

        var before = Snapshots.of(product);
        product.setCurrentCostPrice(finalCostPrice);
        product.setCurrentSalePrice(finalSalePrice);
        product.setUtility(newUtility);

        productPriceHistoryService.logPriceUpdate(product, oldSalePrice, oldCostPrice, batchId);
        changeLogger.changed(ChangedEntity.PRODUCT, product.getId(), label(product), before, Snapshots.of(product));
    }

    /**
     * Updates every variant of a group. When the category changes, the full code changes too: the group gets
     * the requested number if it is free in the new category, otherwise the first free one, and a warning is returned.
     */
    @Transactional
    public List<ProductResponseDTO> updateProductGroup(Long supplierId, Long currentCategoryId, String productCode,
                                                      UpdateProductRequestDTO request) {
        String currentCode = categoryCodeFormatter.format(categoryCodeFormatter.parseNumber(productCode));
        List<Product> siblings = productRepository.findAllBySupplierIdAndCategoryIdAndCode(
                supplierId, currentCategoryId, currentCode);

        if (siblings.isEmpty()) {
            throw new ProductNotFoundException(currentCode, supplierId);
        }

        Product sample = siblings.getFirst();
        Category currentCategory = sample.getCategory();
        String oldFullCode = ProductCodes.fullCode(sample.getSupplier().getCode(), currentCategory.getCode(), currentCode);

        Category finalCategory = currentCategory.getId().equals(request.categoryId())
                ? currentCategory
                : findCategory(request.categoryId());
        boolean categoryChanged = !finalCategory.getId().equals(currentCategory.getId());
        String requestedCode = request.hasCode()
                ? categoryCodeFormatter.format(categoryCodeFormatter.parseNumber(request.code()))
                : null;

        String finalCode = currentCode;
        String warning = null;
        if (categoryChanged) {
            finalCode = codeGenerator.generate(requestedCode, usedProductNumbers(supplierId, finalCategory.getId()),
                    categoryCodeFormatter);
            String newFullCode = ProductCodes.fullCode(sample.getSupplier().getCode(), finalCategory.getCode(), finalCode);
            warning = String.format(PRODUCT_CATEGORY_CHANGE_WARNING, oldFullCode, newFullCode);
        } else if (requestedCode != null && !requestedCode.equals(currentCode)) {
            if (productRepository.existsBySupplierIdAndCategoryIdAndCode(supplierId, finalCategory.getId(), requestedCode)) {
                throw new ProductAlreadyExistsException(requestedCode);
            }
            finalCode = requestedCode;
        }

        AcquisitionType resolvedType = request.hasQuitoCode()
                ? AcquisitionType.QUITO
                : request.acquisitionType();
        assertQuitoModalityRule(sample.getSupplier(), resolvedType);
        String resolvedQuitoCode = request.hasQuitoCode() ? request.quitoCode().trim() : null;
        String resolvedName = request.name().trim();
        if (!NameNormalizer.comparable(resolvedName).equals(NameNormalizer.comparable(sample.getName()))) {
            assertNameAvailable(supplierId, resolvedName, siblings);
        }

        if (sample.getAcquisitionType() != resolvedType || categoryChanged) {
            log.info("Product group changed modality or category: supplierId={}, fullCode {} -> {}, modality {} -> {}, categoryId {} -> {}",
                    supplierId, oldFullCode,
                    ProductCodes.fullCode(sample.getSupplier().getCode(), finalCategory.getCode(), finalCode),
                    sample.getAcquisitionType(), resolvedType, currentCategory.getId(), finalCategory.getId());
        }

        for (Product sibling : siblings) {
            var before = Snapshots.of(sibling);
            sibling.setCode(finalCode);
            sibling.setQuitoCode(resolvedQuitoCode);
            sibling.setName(resolvedName);
            sibling.setAcquisitionType(resolvedType);
            sibling.setCategory(finalCategory);
            changeLogger.changed(ChangedEntity.PRODUCT, sibling.getId(), label(sibling), before, Snapshots.of(sibling));
        }

        log.info("Updated {} records for product group (supplierId={}, categoryId={}, code='{}')",
                siblings.size(), supplierId, finalCategory.getId(), finalCode);
        String groupWarning = warning;
        return siblings.stream().map(p -> ProductResponseDTO.from(p, groupWarning)).toList();
    }

    @Transactional
    public ProductResponseDTO updateVariantLabel(Long id, String newVariant) {
        Product product = productRepository.findByIdWithDetails(id)
                .orElseThrow(() -> new ProductNotFoundException(id));

        Long supplierId = product.getSupplier().getId();
        String cleanVariant = normalizeVariant(newVariant);

        if (!cleanVariant.equalsIgnoreCase(product.getVariant())
                && productRepository.existsBySupplierIdAndCategoryIdAndCodeAndVariantIgnoreCase(
                supplierId, product.getCategory().getId(), product.getCode(), cleanVariant)) {
            throw new ProductAlreadyExistsException(cleanVariant, product.getCode());
        }

        log.info("Updating variant label for id={}: '{}' -> '{}'", id, product.getVariant(), cleanVariant);
        var before = Snapshots.of(product);
        product.setVariant(cleanVariant);
        changeLogger.changed(ChangedEntity.PRODUCT, id, label(product), before, Snapshots.of(product));

        return ProductResponseDTO.from(product);
    }

    @Transactional
    public ProductResponseDTO createVariant(CreateVariantRequestDTO request) {
        String formattedCode = categoryCodeFormatter.format(categoryCodeFormatter.parseNumber(request.productCode()));
        String cleanVariant = normalizeVariant(request.variant());

        log.info("Creating variant '{}' for supplierId={}, productCode='{}'",
                cleanVariant, request.supplierId(), formattedCode);

        List<Product> siblings = productRepository.findAllBySupplierIdAndCategoryIdAndCode(
                request.supplierId(),
                request.categoryId(),
                formattedCode
        );

        if (siblings.isEmpty()) {
            throw new ProductNotFoundException(
                    formattedCode,
                    request.supplierId()
            );
        }

        if (productRepository.existsBySupplierIdAndCategoryIdAndCodeAndVariantIgnoreCase(
                request.supplierId(), request.categoryId(), formattedCode, cleanVariant)) {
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

        Product newVariant = Product.builder()
                .code(template.getCode())
                .quitoCode(template.getQuitoCode())
                .name(template.getName())
                .variant(cleanVariant)
                .currentCostPrice(finalCostPrice)
                .currentSalePrice(finalSalePrice)
                .utility(utility)
                .acquisitionType(template.getAcquisitionType())
                .supplier(template.getSupplier())
                .category(template.getCategory())
                .build();

        Product savedVariant = productRepository.save(newVariant);
        productPriceHistoryService.logInitialPrice(savedVariant);
        changeLogger.created(ChangedEntity.PRODUCT, savedVariant.getId(), label(savedVariant));

        log.info("Variant successfully created: id={}, code='{}', variant='{}'",
                savedVariant.getId(), savedVariant.getCode(), savedVariant.getVariant());

        return ProductResponseDTO.from(savedVariant);
    }

    private static String label(Product product) {
        String variant = product.getVariant() == null ? "" : ", " + product.getVariant();
        return product.getName() + variant;
    }

    private Supplier findSupplier(Long id) {
        return supplierRepository.findById(id).orElseThrow(() -> new SupplierNotFoundException(id));
    }

    private Category findCategory(Long id) {
        return categoryRepository.findById(id).orElseThrow(() -> new CategoryNotFoundException(id));
    }

    private String resolveAndValidateProductCode(ProductRequestDTO request, Long supplierId, Long categoryId) {
        if (request.hasProductCode()) {
            String formattedCode = categoryCodeFormatter.format(categoryCodeFormatter.parseNumber(request.code()));

            if (productRepository.existsBySupplierIdAndCategoryIdAndCode(supplierId, categoryId, formattedCode)) {
                log.warn("Attempt to create a duplicate product: code='{}' already exists for supplierId={}, categoryId={}",
                        formattedCode, supplierId, categoryId);
                throw new ProductAlreadyExistsException(formattedCode);
            }
            return formattedCode;
        }
        return codeGenerator.generate(null, usedProductNumbers(supplierId, categoryId), categoryCodeFormatter);
    }

    private Set<Integer> usedProductNumbers(Long supplierId, Long categoryId) {
        return codeGenerator.usedNumbers(
                productRepository.findCodesBySupplierIdAndCategoryId(supplierId, categoryId), categoryCodeFormatter);
    }

    /**
     * A supplier cannot have two articles with the same name (ignoring capitals, accents and extra spaces).
     * The variants of the group being edited share its name and are excluded.
     */
    private void assertNameAvailable(Long supplierId, String name, List<Product> ownGroup) {
        String wanted = NameNormalizer.comparable(name);
        boolean taken = productRepository.findAllBySupplierIdWithDetails(supplierId).stream()
                .filter(p -> ownGroup.stream().noneMatch(own -> own.getId().equals(p.getId())))
                .anyMatch(p -> NameNormalizer.comparable(p.getName()).equals(wanted));
        if (taken) {
            log.warn("Duplicate article name rejected: supplierId={}, name='{}'", supplierId, name.trim());
            throw new ProductNameAlreadyExistsException(name.trim());
        }
    }

    /** Quito modality belongs to the fixed Quito supplier only, and every article of that supplier is Quito. */
    private void assertQuitoModalityRule(Supplier supplier, AcquisitionType type) {
        boolean isQuitoSupplier = QUITO_SUPPLIER_CODE.equals(supplier.getCode());
        if (type == AcquisitionType.QUITO && !isQuitoSupplier) {
            log.warn("Quito modality rejected for supplier {}", supplier.getCode());
            throw new InvalidQuitoModalityException(
                    "La modalidad Quito solo corresponde al proveedor " + QUITO_SUPPLIER_CODE);
        }
        if (isQuitoSupplier && type != AcquisitionType.QUITO) {
            log.warn("Article of the Quito supplier rejected: it has no Quito code");
            throw new InvalidQuitoModalityException(
                    "Los artículos del proveedor " + QUITO_SUPPLIER_CODE + " (Quito) deben llevar código de Quito");
        }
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
