package com.fintrack.transaction;

import com.fintrack.exception.TransactionNotFoundException;
import com.fintrack.transaction.dto.*;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class TransactionService {
    private final TransactionRepository repository;

    public TransactionService(TransactionRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public TransactionResponse create(TransactionRequest request) {
        Transaction transaction = new Transaction(request.description(), request.amount(),
                request.type(), request.transactionDate());
        return TransactionResponse.from(repository.save(transaction));
    }

    public TransactionPage list(int page, int size) {
        var result = repository.findAll(PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id")));
        return new TransactionPage(result.map(TransactionResponse::from).getContent(), page, size,
                result.getTotalElements(), result.getTotalPages());
    }

    public TransactionResponse get(Long id) {
        return TransactionResponse.from(find(id));
    }

    @Transactional
    public TransactionResponse update(Long id, TransactionRequest request) {
        Transaction transaction = find(id);
        transaction.update(request.description(), request.amount(), request.type(), request.transactionDate());
        return TransactionResponse.from(transaction);
    }

    @Transactional
    public void delete(Long id) {
        repository.delete(find(id));
    }

    private Transaction find(Long id) {
        return repository.findById(id).orElseThrow(() -> new TransactionNotFoundException(id));
    }
}
