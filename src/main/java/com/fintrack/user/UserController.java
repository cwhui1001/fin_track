package com.fintrack.user;

import com.fintrack.user.dto.ProfileUpdateRequest;
import com.fintrack.user.dto.UserResponse;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final UserService service;

    public UserController(UserService service) { this.service = service; }

    @PutMapping("/me/preferences")
    public UserResponse preferences(@Valid @RequestBody com.fintrack.user.dto.PreferencesRequest request) { return service.preferences(request); }

    @PutMapping("/me/password")
    public org.springframework.http.ResponseEntity<Void> password(@Valid @RequestBody com.fintrack.user.dto.PasswordChangeRequest body, jakarta.servlet.http.HttpServletRequest request) {
        service.changePassword(body);
        var session = request.getSession(false);
        if (session != null) session.invalidate();
        org.springframework.security.core.context.SecurityContextHolder.clearContext();
        return org.springframework.http.ResponseEntity.noContent().build();
    }

    @PutMapping("/me")
    public UserResponse update(@Valid @RequestBody ProfileUpdateRequest request) {
        return service.update(request);
    }
}
