package com.fintrack.transaction.dto;

import com.fintrack.category.dto.CategoryResponse;
import com.fintrack.transaction.Transaction;
import com.fintrack.transaction.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;

public record TransactionResponse(Long id, String description, BigDecimal amount,
                                  TransactionType type, LocalDate transactionDate, CategoryResponse category) {
    public static TransactionResponse from(Transaction transaction) {
        return new TransactionResponse(transaction.getId(), transaction.getDescription(),
                transaction.getAmount(), transaction.getType(), transaction.getTransactionDate(),
                CategoryResponse.from(transaction.getCategory()));
    }
}
