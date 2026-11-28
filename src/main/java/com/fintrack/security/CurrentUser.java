package com.fintrack.security;

import com.fintrack.user.User;
import com.fintrack.user.UserRepository;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class CurrentUser {
    private final UserRepository repository;

    public CurrentUser(UserRepository repository) { this.repository = repository; }

    public Long id() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.isAuthenticated()
                && authentication.getPrincipal() instanceof SecurityUser user) {
            return user.getId();
        }
        throw new InsufficientAuthenticationException("Authentication is required");
    }

    @Transactional(readOnly = true)
    public User entity() {
        return repository.findById(id())
                .orElseThrow(() -> new InsufficientAuthenticationException("Authentication is required"));
    }
}
