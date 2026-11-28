package com.fintrack.user.dto;

import jakarta.validation.constraints.*;

public record ProfileUpdateRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(max = 72) String currentPassword
) {
    public ProfileUpdateRequest {
        if (name != null) name = name.trim();
        if (email != null) email = email.trim();
    }

    @AssertTrue(message = "Password must use at most 72 UTF-8 bytes")
    public boolean isPasswordWithinByteLimit() {
        return currentPassword == null || currentPassword.getBytes(java.nio.charset.StandardCharsets.UTF_8).length <= 72;
    }

    @Override
    public String toString() { return "ProfileUpdateRequest[REDACTED]"; }
}
