package com.fintrack.user;

import com.fintrack.auth.dto.RegisterRequest;
import com.fintrack.category.DefaultCategories;
import com.fintrack.exception.ConflictException;
import com.fintrack.security.CurrentUser;
import com.fintrack.user.dto.ProfileUpdateRequest;
import com.fintrack.user.dto.UserResponse;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class UserService {
    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;
    private final DefaultCategories defaultCategories;
    private final CurrentUser currentUser;

    public UserService(UserRepository repository, PasswordEncoder passwordEncoder,
                       DefaultCategories defaultCategories, CurrentUser currentUser) {
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
        this.defaultCategories = defaultCategories;
        this.currentUser = currentUser;
    }

    @Transactional
    public UserResponse register(RegisterRequest request) {
        String email = User.normalizeEmail(request.email());
        checkDuplicate(email, 0L);
        User user = repository.saveAndFlush(new User(request.name(), email, passwordEncoder.encode(request.password())));
        defaultCategories.createFor(user);
        return UserResponse.from(user);
    }

    public UserResponse me() { return UserResponse.from(currentUser.entity()); }

    @Transactional
    public UserResponse update(ProfileUpdateRequest request) {
        User user = currentUser.entity();
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        checkDuplicate(User.normalizeEmail(request.email()), user.getId());
        user.updateProfile(request.name(), request.email());
        repository.flush();
        return UserResponse.from(user);
    }

    private void checkDuplicate(String email, Long excludedId) {
        if (repository.existsByEmailAndIdNot(email, excludedId)) {
            throw new ConflictException("An account with this email already exists");
        }
    }
}
