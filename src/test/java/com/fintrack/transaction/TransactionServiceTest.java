package com.fintrack.transaction;

import com.fintrack.exception.TransactionNotFoundException;
import com.fintrack.transaction.dto.TransactionRequest;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;
import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {
    @Mock TransactionRepository repository;
    @InjectMocks TransactionService service;

    @Test
    void createPreservesDecimalPrecisionAndMapsResponse() {
        when(repository.save(any(Transaction.class))).thenAnswer(invocation -> invocation.getArgument(0));
        var request = new TransactionRequest(" Salary ", new BigDecimal("99999999999999999.99"),
                TransactionType.INCOME, LocalDate.of(2026, 11, 7));
        var response = service.create(request);
        assertThat(response.description()).isEqualTo("Salary");
        assertThat(response.amount()).isEqualByComparingTo("99999999999999999.99");
        assertThat(response.type()).isEqualTo(TransactionType.INCOME);
        assertThat(response.transactionDate()).isEqualTo(request.transactionDate());
        verify(repository).save(any(Transaction.class));
    }

    @Test
    void updateChangesTheManagedEntity() {
        var transaction = new Transaction("Old", new BigDecimal("1"), TransactionType.EXPENSE, LocalDate.now());
        when(repository.findById(1L)).thenReturn(Optional.of(transaction));
        service.update(1L, new TransactionRequest("New", new BigDecimal("2.50"), TransactionType.INCOME, LocalDate.of(2026, 1, 1)));
        assertThat(transaction.getDescription()).isEqualTo("New");
        assertThat(transaction.getAmount()).isEqualByComparingTo("2.50");
        assertThat(transaction.getType()).isEqualTo(TransactionType.INCOME);
        assertThat(transaction.getTransactionDate()).isEqualTo(LocalDate.of(2026, 1, 1));
    }

    @Test
    void missingTransactionCannotBeDeleted() {
        when(repository.findById(42L)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.delete(42L)).isInstanceOf(TransactionNotFoundException.class);
        verify(repository, never()).delete(any(Transaction.class));
    }
}
