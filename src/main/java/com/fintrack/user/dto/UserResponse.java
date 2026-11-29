package com.fintrack.user.dto;

import com.fintrack.user.User;
import java.time.Instant;

public record UserResponse(Long id, String name, String email, Instant createdAt, Instant updatedAt, String theme, String defaultCurrency, String currencyDisplay) {
    public static UserResponse from(User user) {
        return new UserResponse(user.getId(), user.getName(), user.getEmail(), user.getCreatedAt(), user.getUpdatedAt(), user.getTheme(), user.getDefaultCurrency(), user.getCurrencyDisplay());
    }
}
