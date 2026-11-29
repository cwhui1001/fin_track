package com.fintrack.security;

import com.fintrack.user.User;
import java.io.Serial;
import java.util.List;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

public final class SecurityUser extends org.springframework.security.core.userdetails.User {
    @Serial
    private static final long serialVersionUID = 1L;
    private final Long id;
    private final long passwordVersion;
    public long getPasswordVersion() { return passwordVersion; }

    public SecurityUser(User user) {
        super(user.getEmail(), user.getPasswordHash(), List.of(new SimpleGrantedAuthority("ROLE_USER")));
        this.id = user.getId();
        this.passwordVersion = user.getPasswordVersion();
    }

    public Long getId() { return id; }
}
