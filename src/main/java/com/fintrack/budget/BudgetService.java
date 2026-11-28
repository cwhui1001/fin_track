package com.fintrack.budget;

import com.fintrack.security.CurrentUser;
import com.fintrack.budget.dto.BudgetPage;
import com.fintrack.budget.dto.BudgetRequest;
import com.fintrack.budget.dto.BudgetResponse;
import com.fintrack.category.Category;
import com.fintrack.category.CategoryService;
import com.fintrack.category.dto.CategoryResponse;
import com.fintrack.exception.ConflictException;
import com.fintrack.exception.ResourceNotFoundException;
import com.fintrack.transaction.TransactionRepository;
import com.fintrack.transaction.TransactionType;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class BudgetService {
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal WARNING_RATIO = new BigDecimal("0.80");

    private final BudgetRepository repository;
    private final CategoryService categoryService;
    private final TransactionRepository transactionRepository;
    private final CurrentUser currentUser;

    public BudgetService(BudgetRepository repository, CategoryService categoryService,
                         TransactionRepository transactionRepository, CurrentUser currentUser) {
        this.repository = repository;
        this.categoryService = categoryService;
        this.transactionRepository = transactionRepository;
        this.currentUser = currentUser;
    }

    @Transactional
    public BudgetResponse create(BudgetRequest request) {
        Category category = categoryService.requireType(request.categoryId(), TransactionType.EXPENSE);
        checkDuplicate(request, 0L);
        Budget budget = repository.saveAndFlush(
                new Budget(category, request.year(), request.month(), request.limitAmount()));
        return response(budget);
    }

    public BudgetResponse get(Long id) { return response(find(id)); }

    public BudgetPage list(int page, int size, Integer year, Integer month, Long categoryId) {
        Long ownerId = currentUser.id();
        Specification<Budget> specification = (root, query, builder) -> {
            var predicates = new ArrayList<Predicate>();
            predicates.add(builder.equal(root.get("owner").get("id"), ownerId));
            if (year != null) predicates.add(builder.equal(root.get("year"), year));
            if (month != null) predicates.add(builder.equal(root.get("month"), month));
            if (categoryId != null) predicates.add(builder.equal(root.get("category").get("id"), categoryId));
            return builder.and(predicates.toArray(Predicate[]::new));
        };
        var result = repository.findAll(specification, PageRequest.of(page, size,
                Sort.by(Sort.Direction.DESC, "year", "month", "id")));
        return new BudgetPage(result.map(this::response).getContent(), page, size,
                result.getTotalElements(), result.getTotalPages());
    }

    @Transactional
    public BudgetResponse update(Long id, BudgetRequest request) {
        Budget budget = find(id);
        Category category = categoryService.requireType(request.categoryId(), TransactionType.EXPENSE);
        checkDuplicate(request, id);
        budget.update(category, request.year(), request.month(), request.limitAmount());
        repository.flush();
        return response(budget);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    private Budget find(Long id) {
        return repository.findByIdAndOwnerId(id, currentUser.id()).orElseThrow(() -> new ResourceNotFoundException("Budget", id));
    }

    private void checkDuplicate(BudgetRequest request, Long excludedId) {
        if (repository.existsByOwnerIdAndCategoryIdAndYearAndMonthAndIdNot(
                currentUser.id(), request.categoryId(), request.year(), request.month(), excludedId)) {
            throw new ConflictException("A budget already exists for this category, month, and year");
        }
    }

    private BudgetResponse response(Budget budget) {
        YearMonth period = YearMonth.of(budget.getYear(), budget.getMonth());
        BigDecimal spent = transactionRepository.sumAmount(currentUser.id(), TransactionType.EXPENSE, budget.getCategory().getId(),
                period.atDay(1), period.atEndOfMonth()).setScale(2, RoundingMode.HALF_UP);
        BigDecimal limit = budget.getLimitAmount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal utilization = spent.multiply(HUNDRED).divide(limit, 2, RoundingMode.HALF_UP);
        BudgetStatus status = spent.compareTo(limit) > 0 ? BudgetStatus.EXCEEDED
                : spent.compareTo(limit.multiply(WARNING_RATIO)) >= 0 ? BudgetStatus.WARNING : BudgetStatus.NORMAL;
        return new BudgetResponse(budget.getId(), CategoryResponse.from(budget.getCategory()),
                budget.getYear(), budget.getMonth(), limit, spent, limit.subtract(spent), utilization, status);
    }
}
