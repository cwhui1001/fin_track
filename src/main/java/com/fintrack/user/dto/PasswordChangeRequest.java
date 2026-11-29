package com.fintrack.user.dto;
import com.fintrack.user.validation.StrongPassword;
import jakarta.validation.constraints.*;
import java.nio.charset.StandardCharsets;
public record PasswordChangeRequest(@NotBlank @Size(max = 72) String currentPassword, @NotBlank @StrongPassword String newPassword) {
 @AssertTrue(message = "Current password must use at most 72 UTF-8 bytes")
 public boolean isPasswordWithinByteLimit() { return currentPassword == null || currentPassword.getBytes(StandardCharsets.UTF_8).length <= 72; }
 @Override public String toString() { return "PasswordChangeRequest[REDACTED]"; }
}
