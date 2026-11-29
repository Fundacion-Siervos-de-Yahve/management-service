package org.fundacionsiervos.management.category.service;

import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.category.component.CategoryCodeFormatter;
import org.fundacionsiervos.management.category.dto.CategoryRequestDTO;
import org.fundacionsiervos.management.category.dto.CategoryResponseDTO;
import org.fundacionsiervos.management.category.entity.Category;
import org.fundacionsiervos.management.category.exception.CategoryCodeAlreadyExistsException;
import org.fundacionsiervos.management.category.exception.CategoryNotFoundException;
import org.fundacionsiervos.management.category.repository.CategoryRepository;
import org.fundacionsiervos.management.common.code.CodeGenerator;
import org.fundacionsiervos.management.supplier.service.SupplierCategoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Slf4j
@Service
public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final CategoryCodeFormatter categoryCodeFormatter;
    private final CodeGenerator codeGenerator;
    private final SupplierCategoryService supplierCategoryService;

    public CategoryService(CategoryRepository categoryRepository, CategoryCodeFormatter categoryCodeFormatter, CodeGenerator codeGenerator, SupplierCategoryService supplierCategoryService) {
        this.categoryRepository = categoryRepository;
        this.categoryCodeFormatter = categoryCodeFormatter;
        this.codeGenerator = codeGenerator;
        this.supplierCategoryService = supplierCategoryService;
    }

    @Transactional
    public CategoryResponseDTO createCategory(CategoryRequestDTO categoryRequest) {
        String finalCode = generateCategoryCode(categoryRequest);

        Category newCategory = categoryRepository.save(
                new Category(finalCode, categoryRequest.name())
        );

        log.info("New Category created {}", newCategory.getCode());

        return CategoryResponseDTO.ofCreated(newCategory, categoryRequest);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponseDTO> getAllCategories() {
        log.info("Fetching all categories");

        return categoryRepository.findAll()
                .stream()
                .map(CategoryResponseDTO::of)
                .toList();
    }

    @Transactional
    public CategoryResponseDTO updateCategory(Long id, CategoryRequestDTO categoryRequestDTO) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new CategoryNotFoundException(id));

        if (categoryRequestDTO.hasCode()) {
            String requestedCode = categoryRequestDTO.code();

            if (!category.getCode().equalsIgnoreCase(requestedCode)
                    && categoryRepository.existsByCode(requestedCode)) {
                throw new CategoryCodeAlreadyExistsException(requestedCode);
            }

            category.setCode(requestedCode);
            supplierCategoryService.updateCodesByCategory(id, requestedCode);
        }

        category.setName(categoryRequestDTO.name());

        return CategoryResponseDTO.of(category);
    }

    private String generateCategoryCode(CategoryRequestDTO categoryRequest) {
        return codeGenerator.generate(
                categoryRequest.hasCode() ? categoryRequest.code() : null,
                getNextCode(),
                categoryRepository::existsByCode,
                categoryCodeFormatter
        );
    }

    private int getNextCode() {
        Integer maxNumericCode = categoryRepository.findMaxNumericCode();
        return maxNumericCode == null ? 1 : maxNumericCode +1;
    }
}
