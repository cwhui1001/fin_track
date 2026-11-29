package com.fintrack.savings.dto;
import com.fintrack.savings.ContributionKind;
import jakarta.validation.constraints.*;
import java.math.BigDecimal;
public record ContributionRequest(
 @NotNull ContributionKind kind,
 @NotNull @DecimalMin("0.01") @Digits(integer = 17, fraction = 2) BigDecimal amount,
 @Size(max = 255) String note
) {}
