package com.fintrack.category;

import com.fintrack.transaction.TransactionType;
import com.fintrack.user.User;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class DefaultCategories {
    private static final List<String> INCOME = List.of("Salary", "Freelance", "Allowance", "Gifts", "Other Income");
    private static final List<String> EXPENSE = List.of("Food & Drinks", "Transportation", "Shopping", "Entertainment",
            "Bills & Utilities", "Education", "Healthcare", "Other");
    private final CategoryRepository repository;

    public DefaultCategories(CategoryRepository repository) { this.repository = repository; }

    public void createFor(User user) {
        List<Category> categories = new ArrayList<>();
        INCOME.forEach(name -> categories.add(new Category(name, TransactionType.INCOME, user)));
        EXPENSE.forEach(name -> categories.add(new Category(name, TransactionType.EXPENSE, user)));
        repository.saveAllAndFlush(categories);
    }
}
