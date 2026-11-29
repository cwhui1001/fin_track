package com.fintrack.user;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.Instant;
import java.util.Locale;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 254)
    private String email;

    @Column(name = "password_hash", nullable = false, length = 100)
    private String passwordHash;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @JdbcTypeCode(SqlTypes.TIMESTAMP)
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(nullable = false, length = 10) private String theme = "SYSTEM";
    @Column(name = "default_currency", nullable = false, length = 3) private String defaultCurrency = "MYR";
    @Column(name = "currency_display", nullable = false, length = 10) private String currencyDisplay = "SYMBOL";
    @Column(name = "password_version", nullable = false) private long passwordVersion;

    public void updatePreferences(String theme, String defaultCurrency, String currencyDisplay) {
        this.theme = theme; this.defaultCurrency = defaultCurrency; this.currencyDisplay = currencyDisplay;
    }
    public void changePassword(String hash) { passwordHash = hash; passwordVersion++; }
    public String getTheme() { return theme; }
    public String getDefaultCurrency() { return defaultCurrency; }
    public String getCurrencyDisplay() { return currencyDisplay; }
    @JsonIgnore public long getPasswordVersion() { return passwordVersion; }

    protected User() { }

    public User(String name, String email, String passwordHash) {
        updateProfile(name, email);
        this.passwordHash = passwordHash;
    }

    public void updateProfile(String name, String email) {
        this.name = name.trim();
        this.email = normalizeEmail(email);
    }

    public static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    @JsonIgnore
    public String getPasswordHash() { return passwordHash; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
