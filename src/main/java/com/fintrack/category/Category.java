package com.fintrack.category;

import com.fintrack.transaction.TransactionType;
import com.fintrack.user.User;
import jakarta.persistence.FetchType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.Locale;

@Entity
@Table(name = "categories")
public class Category {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(name = "name_key", nullable = false, length = 100)
    private String nameKey;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TransactionType type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", updatable = false)
    private User owner;

    protected Category() { }

    public Category(String name, TransactionType type, User owner) {
        this.owner = owner;
        update(name, type);
    }

    public void update(String name, TransactionType type) {
        this.name = name.trim();
        this.nameKey = this.name.toLowerCase(Locale.ROOT);
        this.type = type;
    }

    public User getOwner() { return owner; }
    public Long getId() { return id; }
    public String getName() { return name; }
    public TransactionType getType() { return type; }
}
