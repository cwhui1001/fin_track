package com.fintrack.user.dto;
import jakarta.validation.constraints.*;
public record PreferencesRequest(
 @NotNull @Pattern(regexp = "LIGHT|DARK|SYSTEM") String theme,
 @NotNull @Pattern(regexp = "MYR") String defaultCurrency,
 @NotNull @Pattern(regexp = "SYMBOL|CODE") String currencyDisplay
) {}
