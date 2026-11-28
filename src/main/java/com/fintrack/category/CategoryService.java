package com.fintrack.category;

import com.fintrack.security.CurrentUser;
import com.fintrack.category.dto.CategoryRequest;
import com.fintrack.category.dto.CategoryResponse;
import com.fintrack.exception.ConflictException;
import com.fintrack.exception.InvalidRequestException;
import com.fintrack.exception.ResourceNotFoundException;
import com.fintrack.transaction.TransactionType;
import java.util.List;
import java.util.Locale;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class CategoryService {
    private final CategoryRepository repository;

    private final CurrentUser currentUser;

    public CategoryService(CategoryRepository repository, CurrentUser currentUser) {
        this.repository = repository;
        this.currentUser = currentUser;
    }

    public List<CategoryResponse> list(TransactionType type) {
        List<Category> categories = type == null
                ? repository.findAllByOwnerId(currentUser.id(), Sort.by("type", "name", "id"))
                : repository.findByOwnerIdAndTypeOrderByNameAscIdAsc(currentUser.id(), type);
        return categories.stream().map(CategoryResponse::from).toList();
    }

    public CategoryResponse get(Long id) {
        return CategoryResponse.from(find(id));
    }

    @Transactional
    public CategoryResponse create(CategoryRequest request) {
        checkDuplicate(request, 0L);
        return CategoryResponse.from(repository.saveAndFlush(new Category(request.name(), request.type(), currentUser.entity())));
    }

    @Transactional
    public CategoryResponse update(Long id, CategoryRequest request) {
        Category category = find(id);
        if (category.getType() != request.type() && repository.countUsages(id, currentUser.id()) > 0) {
            throw new ConflictException("Cannot change the type of a category used by transactions or budgets");
        }
        checkDuplicate(request, id);
        category.update(request.name(), request.type());
        repository.flush();
        return CategoryResponse.from(category);
    }

    @Transactional
    public void delete(Long id) {
        Category category = find(id);
        if (repository.countUsages(id, currentUser.id()) > 0) {
            throw new ConflictException("Cannot delete a category used by transactions or budgets");
        }
        repository.delete(category);
        repository.flush();
    }

    public Category requireType(Long id, TransactionType type) {
        Category category = find(id);
        if (category.getType() != type) {
            throw new InvalidRequestException("Category type must match the transaction or budget type");
        }
        return category;
    }

    private Category find(Long id) {
        return repository.findByIdAndOwnerId(id, currentUser.id()).orElseThrow(() -> new ResourceNotFoundException("Category", id));
    }

    private void checkDuplicate(CategoryRequest request, Long excludedId) {
        String key = request.name().trim().toLowerCase(Locale.ROOT);
        if (repository.existsByOwnerIdAndNameKeyAndTypeAndIdNot(currentUser.id(), key, request.type(), excludedId)) {
            throw new ConflictException("A category with this name and type already exists");
        }
    }
}
