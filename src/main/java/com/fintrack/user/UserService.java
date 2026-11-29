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
        User user = repository.lockById(currentUser.id()).orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        checkDuplicate(User.normalizeEmail(request.email()), user.getId());
        user.updateProfile(request.name(), request.email());
        repository.flush();
        return UserResponse.from(user);
    }

    @Transactional
    public UserResponse preferences(com.fintrack.user.dto.PreferencesRequest request) {
        User user = repository.lockById(currentUser.id()).orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        user.updatePreferences(request.theme(), request.defaultCurrency(), request.currencyDisplay());
        repository.flush();
        return UserResponse.from(user);
    }

    @Transactional
    public void changePassword(com.fintrack.user.dto.PasswordChangeRequest request) {
        User user = repository.lockById(currentUser.id()).orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (!passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) throw new BadCredentialsException("Invalid credentials");
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) throw new com.fintrack.exception.InvalidRequestException("Choose a different password");
        user.changePassword(passwordEncoder.encode(request.newPassword()));
        repository.flush();
    }

    private void checkDuplicate(String email, Long excludedId) {
        if (repository.existsByEmailAndIdNot(email, excludedId)) {
            throw new ConflictException("An account with this email already exists");
        }
    }
}
