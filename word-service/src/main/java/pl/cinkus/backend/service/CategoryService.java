package pl.cinkus.backend.service;

import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.cinkus.backend.dto.CategoryDTO;
import pl.cinkus.backend.entity.Category;
import pl.cinkus.backend.exception.ErrorCode;
import pl.cinkus.backend.exception.WordServiceException;
import pl.cinkus.backend.repository.CategoryRepository;
import pl.cinkus.backend.repository.WordDataRepository;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class CategoryService {
    private static final int MAX_CATEGORY_NAME_LENGTH = 100;
    private static final String FALLBACK_CATEGORY_NAME = "NOT_LEARNED";

    private final CategoryRepository categoryRepository;
    private final WordDataRepository wordDataRepository;

    @Transactional(readOnly = true)
    public List<CategoryDTO> getUserCategories(UUID ownerId) {
        return categoryRepository.findAllByOwnerIdOrOwnerIdIsNullOrderByNameAsc(ownerId).stream()
                .map(CategoryService::toDTO)
                .toList();
    }

    @Transactional
    public CategoryDTO addCategory(String inputName, UUID ownerId) {
        String name = validateAndNormalizeName(inputName);
        if (isCategoryNameTaken(name, ownerId)) {
            throw new WordServiceException(ErrorCode.DUPLICATE_CATEGORY, "A category with this name already exists");
        }

        Category category = Category.builder()
                .id(UUID.randomUUID())
                .name(name)
                .ownerId(ownerId)
                .build();
        return toDTO(categoryRepository.saveAndFlush(category));
    }

    @Transactional
    public CategoryDTO updateCategory(UUID categoryId, String inputName, UUID ownerId) {
        Category category = getOwnedCategory(categoryId, ownerId);
        String name = validateAndNormalizeName(inputName);
        if (isCategoryNameTakenByAnotherCategory(name, ownerId, categoryId)) {
            throw new WordServiceException(ErrorCode.DUPLICATE_CATEGORY, "A category with this name already exists");
        }

        category.setName(name);
        return toDTO(categoryRepository.saveAndFlush(category));
    }

    @Transactional
    public void deleteCategory(UUID categoryId, UUID ownerId) {
        Category category = getOwnedCategory(categoryId, ownerId);
        Category fallbackCategory = categoryRepository
                .findByOwnerIdIsNullAndNameIgnoreCase(FALLBACK_CATEGORY_NAME)
                .orElseThrow(() -> new WordServiceException(
                        ErrorCode.CATEGORY_NOT_FOUND,
                        "The NOT_LEARNED fallback category is not available"
                ));

        wordDataRepository.reassignCategory(ownerId, categoryId, fallbackCategory);
        categoryRepository.delete(category);
    }

    @Transactional(readOnly = true)
    public Category getAvailableCategory(UUID categoryId, UUID ownerId) {
        Category category = categoryId == null
                ? null
                : categoryRepository.findById(categoryId).orElse(null);
        if (category == null || (category.getOwnerId() != null && !category.getOwnerId().equals(ownerId))) {
            throw new WordServiceException(ErrorCode.CATEGORY_NOT_FOUND, "Category not found for this user");
        }
        return category;
    }

    private Category getOwnedCategory(UUID categoryId, UUID ownerId) {
        Category category = categoryRepository.findById(categoryId).orElse(null);
        if (category == null || !ownerId.equals(category.getOwnerId())) {
            throw new WordServiceException(ErrorCode.CATEGORY_NOT_FOUND, "Category not found for this user");
        }
        return category;
    }

    private boolean isCategoryNameTaken(String name, UUID ownerId) {
        return categoryRepository.existsByOwnerIdAndNameIgnoreCase(ownerId, name)
                || categoryRepository.existsByOwnerIdIsNullAndNameIgnoreCase(name);
    }

    private boolean isCategoryNameTakenByAnotherCategory(String name, UUID ownerId, UUID categoryId) {
        return categoryRepository.existsByOwnerIdAndNameIgnoreCaseAndIdNot(ownerId, name, categoryId)
                || categoryRepository.existsByOwnerIdIsNullAndNameIgnoreCase(name);
    }

    public static CategoryDTO toDTO(Category category) {
        return CategoryDTO.builder()
                .id(category.getId().toString())
                .name(category.getName())
                .isDefault(category.getOwnerId() == null)
                .build();
    }

    private String validateAndNormalizeName(String inputName) {
        if (inputName == null || inputName.isBlank()) {
            throw new WordServiceException(ErrorCode.INVALID_CATEGORY, "Category name cannot be empty");
        }
        String name = inputName.trim();
        if (name.length() > MAX_CATEGORY_NAME_LENGTH) {
            throw new WordServiceException(
                    ErrorCode.INVALID_CATEGORY,
                    "Category name cannot be longer than " + MAX_CATEGORY_NAME_LENGTH + " characters"
            );
        }
        return name;
    }
}
