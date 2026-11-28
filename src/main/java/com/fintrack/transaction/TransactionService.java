package com.fintrack.transaction;

import com.fintrack.category.Category;
import com.fintrack.security.CurrentUser;
import com.fintrack.category.CategoryService;
import com.fintrack.exception.TransactionNotFoundException;
import com.fintrack.exception.InvalidRequestException;
import java.util.Map;
import com.fintrack.transaction.dto.TransactionPage;
import com.fintrack.transaction.dto.TransactionRequest;
import com.fintrack.transaction.dto.TransactionResponse;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TransactionService {
    private final TransactionRepository repository;
    private final CategoryService categoryService;
    private final CurrentUser currentUser;

    public TransactionService(TransactionRepository repository, CategoryService categoryService, CurrentUser currentUser) {
        this.repository = repository;
        this.categoryService = categoryService;
        this.currentUser = currentUser;
    }

    @Transactional
    public TransactionResponse create(TransactionRequest request) {
        Category category = categoryService.requireType(request.categoryId(), request.type());
        Transaction transaction = new Transaction(request.description(), request.amount(),
                request.type(), request.transactionDate(), category);
        return TransactionResponse.from(repository.save(transaction));
    }

    public TransactionPage list(int page, int size, TransactionFilter filter) {
        return list(page, size, filter, Sort.by(Sort.Direction.DESC, "id"));
    }

    public TransactionPage list(int page, int size, TransactionFilter filter, String sortBy, Sort.Direction direction) {
        String property = Map.of("id", "id", "date", "transactionDate", "amount", "amount",
                "description", "description", "type", "type").get(sortBy);
        if (property == null) throw new InvalidRequestException("sortBy must be id, date, amount, description, or type");
        Sort sort = Sort.by(direction, property);
        if (!property.equals("id")) sort = sort.and(Sort.by(Sort.Direction.DESC, "id"));
        return list(page, size, filter, sort);
    }

    public TransactionPage recent(int page, int size, TransactionFilter filter) {
        return list(page, size, filter, Sort.by(Sort.Direction.DESC, "transactionDate", "id"));
    }

    private TransactionPage list(int page, int size, TransactionFilter filter, Sort sort) {
        var result = repository.findAll(filter.specification(currentUser.id()), PageRequest.of(page, size, sort));
        return new TransactionPage(result.map(TransactionResponse::from).getContent(), page, size,
                result.getTotalElements(), result.getTotalPages());
    }

    public TransactionResponse get(Long id) {
        return TransactionResponse.from(find(id));
    }

    @Transactional
    public TransactionResponse update(Long id, TransactionRequest request) {
        Transaction transaction = find(id);
        Category category = categoryService.requireType(request.categoryId(), request.type());
        transaction.update(request.description(), request.amount(), request.type(), request.transactionDate(), category);
        return TransactionResponse.from(transaction);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    private Transaction find(Long id) {
        return repository.findByIdAndOwnerId(id, currentUser.id()).orElseThrow(() -> new TransactionNotFoundException(id));
    }
}
