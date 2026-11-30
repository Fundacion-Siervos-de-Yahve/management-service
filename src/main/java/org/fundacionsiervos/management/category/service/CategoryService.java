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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.fundacionsiervos.management.common.GlobalConstants.DEFAULT_CATEGORY_CODE;

@Slf4j
@Service
public class CategoryService {
    private final CategoryRepository categoryRepository;
    private final CategoryCodeFormatter categoryCodeFormatter;
    private final CodeGenerator codeGenerator;

    public CategoryService(CategoryRepository categoryRepository, CategoryCodeFormatter categoryCodeFormatter, CodeGenerator codeGenerator) {
        this.categoryRepository = categoryRepository;
        this.categoryCodeFormatter = categoryCodeFormatter;
        this.codeGenerator = codeGenerator;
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
        log.debug("Fetching all categories");

        return categoryRepository.findAllOrderedByCode()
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
        }

        category.setName(categoryRequestDTO.name());
        log.info("Category updated: id={}, code={}", id, category.getCode());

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
        Integer maxNumericCode = categoryRepository.findMaxNumericCodeExcluding(DEFAULT_CATEGORY_CODE);
        int next = maxNumericCode == null ? 1 : maxNumericCode + 1;
        return next == Integer.parseInt(DEFAULT_CATEGORY_CODE) ? next + 1 : next;
    }
}
