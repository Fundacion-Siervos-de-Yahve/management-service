package org.fundacionsiervos.management.supplier.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.category.entity.Category;
import org.fundacionsiervos.management.category.exception.CategoryNotFoundException;
import org.fundacionsiervos.management.category.repository.CategoryRepository;
import org.fundacionsiervos.management.category.service.CategoryService;
import org.fundacionsiervos.management.supplier.entity.Supplier;
import org.fundacionsiervos.management.supplier.entity.SupplierCategory;
import org.fundacionsiervos.management.supplier.exception.SupplierNotFoundException;
import org.fundacionsiervos.management.supplier.repository.SupplierCategoryRepository;
import org.fundacionsiervos.management.supplier.repository.SupplierRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
@RequiredArgsConstructor
public class SupplierCategoryService {
    private final SupplierCategoryRepository supplierCategoryRepository;
    private final SupplierRepository supplierRepository;
    private final CategoryRepository categoryRepository;

    @Transactional
    public SupplierCategory findOrCreate(Long supplierId, Long categoryId) {
        return supplierCategoryRepository.findBySupplierIdAndCategoryId(supplierId, categoryId)
                .orElseGet(() -> createAssociation(supplierId, categoryId));
    }

    private SupplierCategory createAssociation(Long supplierId, Long categoryId) {
        Supplier supplier = supplierRepository.findById(supplierId)
                .orElseThrow(() -> new SupplierNotFoundException(supplierId));
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new CategoryNotFoundException(categoryId));

        SupplierCategory supplierCategory = new SupplierCategory(supplier, category);
        SupplierCategory saved = supplierCategoryRepository.save(supplierCategory);

        log.info("New association created: supplierId={}, categoryId={}, generatedCode='{}'",
                supplierId, categoryId, saved.getSupplierCategoryCode());

        return saved;
    }

    @Transactional
    public void updateCodesBySupplier(Long supplierId, String newSupplierCode) {
        List<SupplierCategory> associations = supplierCategoryRepository.findAllBySupplierIdWithDetails(supplierId);

        if (associations.isEmpty()) {
            return;
        }

        for (SupplierCategory sc : associations) {
            String updatedCode = newSupplierCode + sc.getCategory().getCode();
            sc.setSupplierCategoryCode(updatedCode);
        }

        log.info("Updated {} supplier_category_code entries for supplierId={} with new code='{}'",
                associations.size(), supplierId, newSupplierCode);
    }

    @Transactional
    public void updateCodesByCategory(Long categoryId, String newCategoryCode) {
        List<SupplierCategory> associations = supplierCategoryRepository.findAllByCategoryIdWithDetails(categoryId);

        if (associations.isEmpty()) {
            return;
        }

        for (SupplierCategory sc : associations) {
            String updatedCode = sc.getSupplier().getCode() + newCategoryCode;
            sc.setSupplierCategoryCode(updatedCode);
        }

        log.info("Updated {} supplier_category_code entries for categoryId={} with new code='{}'",
                associations.size(), categoryId, newCategoryCode);
    }

}

