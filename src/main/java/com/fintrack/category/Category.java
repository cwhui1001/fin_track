package com.fintrack.category;

import com.fintrack.transaction.TransactionType;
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

    protected Category() { }

    public Category(String name, TransactionType type) {
        update(name, type);
    }

    public void update(String name, TransactionType type) {
        this.name = name.trim();
        this.nameKey = this.name.toLowerCase(Locale.ROOT);
        this.type = type;
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public TransactionType getType() { return type; }
}
