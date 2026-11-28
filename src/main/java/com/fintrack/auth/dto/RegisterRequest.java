package com.fintrack.auth.dto;

import com.fintrack.user.validation.StrongPassword;
import jakarta.validation.constraints.*;

public record RegisterRequest(
        @NotBlank @Size(max = 100) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @StrongPassword String password
) {
    public RegisterRequest {
        if (name != null) name = name.trim();
        if (email != null) email = email.trim();
    }

    @Override
    public String toString() { return "RegisterRequest[REDACTED]"; }
}
