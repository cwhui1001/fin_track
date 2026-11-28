package com.fintrack.transaction;

import com.fintrack.category.Category;
import com.fintrack.user.User;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "transactions")
public class Transaction {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 255)
    private String description;

    @Column(nullable = false, precision = 19, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TransactionType type;

    @Column(name = "transaction_date", nullable = false)
    private LocalDate transactionDate;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", updatable = false)
    private User owner;

    protected Transaction() { }

    public Transaction(String description, BigDecimal amount, TransactionType type, LocalDate transactionDate, Category category) {
        this.owner = category.getOwner();
        update(description, amount, type, transactionDate, category);
    }

    public void update(String description, BigDecimal amount, TransactionType type, LocalDate transactionDate, Category category) {
        this.description = description.trim();
        this.amount = amount;
        this.type = type;
        this.transactionDate = transactionDate;
        this.category = category;
    }

    public Category getCategory() { return category; }

    public User getOwner() { return owner; }
    public Long getId() { return id; }
    public String getDescription() { return description; }
    public BigDecimal getAmount() { return amount; }
    public TransactionType getType() { return type; }
    public LocalDate getTransactionDate() { return transactionDate; }
}
