package com.fintrack.transaction.dto;

import com.fintrack.transaction.TransactionType;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record TransactionRequest(
        @NotBlank @Size(max = 255) String description,
        @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
        @NotNull TransactionType type,
        @NotNull LocalDate transactionDate,
        @NotNull @Positive Long categoryId
) {
    @AssertTrue(message = "transactionDate must use a year between 1000 and 9999")
    public boolean isDateSupported() {
        return transactionDate == null || (transactionDate.getYear() >= 1000 && transactionDate.getYear() <= 9999);
    }
}
