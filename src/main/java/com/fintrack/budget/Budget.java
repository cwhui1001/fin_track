package com.fintrack.budget;

import com.fintrack.category.Category;
import com.fintrack.user.User;
import com.fintrack.transaction.TransactionType;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "budgets")
public class Budget {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    // This fixed discriminator lets the database enforce expense-only categories.
    @Enumerated(EnumType.STRING)
    @Column(name = "category_type", nullable = false, length = 10, updatable = false)
    private TransactionType categoryType = TransactionType.EXPENSE;

    @Column(name = "budget_year", nullable = false)
    private int year;

    @Column(name = "budget_month", nullable = false)
    private int month;

    @Column(name = "limit_amount", nullable = false, precision = 19, scale = 2)
    private BigDecimal limitAmount;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", updatable = false)
    private User owner;

    protected Budget() { }

    public Budget(Category category, int year, int month, BigDecimal limitAmount) {
        this.owner = category.getOwner();
        update(category, year, month, limitAmount);
    }

    public void update(Category category, int year, int month, BigDecimal limitAmount) {
        this.category = category;
        this.year = year;
        this.month = month;
        this.limitAmount = limitAmount;
    }

    public User getOwner() { return owner; }
    public Long getId() { return id; }
    public Category getCategory() { return category; }
    public int getYear() { return year; }
    public int getMonth() { return month; }
    public BigDecimal getLimitAmount() { return limitAmount; }
}
