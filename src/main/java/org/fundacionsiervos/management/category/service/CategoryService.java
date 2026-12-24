package org.fundacionsiervos.management.category.service;

import org.fundacionsiervos.management.change.service.Snapshots;
import org.fundacionsiervos.management.change.service.ChangeLogger;
import org.fundacionsiervos.management.change.entity.ChangedEntity;
import lombok.extern.slf4j.Slf4j;
import org.fundacionsiervos.management.category.component.CategoryCodeFormatter;
import org.fundacionsiervos.management.category.dto.CategoryRequestDTO;
import org.fundacionsiervos.management.category.dto.CategoryResponseDTO;
import org.fundacionsiervos.management.category.entity.Category;
import org.fundacionsiervos.management.category.exception.CategoryCodeAlreadyExistsException;
import org.fundacionsiervos.management.category.exception.CategoryNotFoundException;
import org.fundacionsiervos.management.category.exception.DefaultCategoryProtectedException;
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
    private final ChangeLogger changeLogger;

    public CategoryService(CategoryRepository categoryRepository, CategoryCodeFormatter categoryCodeFormatter, CodeGenerator codeGenerator,
                           ChangeLogger changeLogger) {
        this.categoryRepository = categoryRepository;
        this.categoryCodeFormatter = categoryCodeFormatter;
        this.codeGenerator = codeGenerator;
        this.changeLogger = changeLogger;
    }

    @Transactional
    public CategoryResponseDTO createCategory(CategoryRequestDTO categoryRequest) {
        String finalCode = generateCategoryCode(categoryRequest);

        Category newCategory = categoryRepository.save(
                new Category(finalCode, categoryRequest.name())
        );

        changeLogger.created(ChangedEntity.CATEGORY, newCategory.getId(), newCategory.getName());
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

        if (DEFAULT_CATEGORY_CODE.equals(category.getCode())) {
            log.warn("Attempt to modify the default category: id={}", id);
            throw new DefaultCategoryProtectedException();
        }

        var before = Snapshots.of(category);
        if (categoryRequestDTO.hasCode()) {
            String requestedCode = categoryRequestDTO.code();

            if (!category.getCode().equalsIgnoreCase(requestedCode)
                    && categoryRepository.existsByCode(requestedCode)) {
                throw new CategoryCodeAlreadyExistsException(requestedCode);
            }

            category.setCode(requestedCode);
        }

        category.setName(categoryRequestDTO.name());
        changeLogger.changed(ChangedEntity.CATEGORY, id, category.getName(), before, Snapshots.of(category));
        log.info("Category updated: id={}, code={}", id, category.getCode());

        return CategoryResponseDTO.of(category);
    }

    private String generateCategoryCode(CategoryRequestDTO categoryRequest) {
        return codeGenerator.generate(
                categoryRequest.hasCode() ? categoryRequest.code() : null,
                codeGenerator.usedNumbers(categoryRepository.findAllCodes(), categoryCodeFormatter),
                categoryCodeFormatter
        );
    }
}
