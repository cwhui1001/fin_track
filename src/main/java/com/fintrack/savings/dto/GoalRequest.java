package com.fintrack.savings.dto;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;
public record GoalRequest(
 @NotBlank @Size(max = 100) String name,
 @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal targetAmount,
 @NotNull LocalDate targetDate,
 @Size(max = 1000) String description
) {
 @AssertTrue(message = "Target date must be between years 1000 and 9999")
 public boolean isDateWithinRange() { return targetDate == null || targetDate.getYear() >= 1000 && targetDate.getYear() <= 9999; }
}
