package com.fintrack;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintrack.budget.BudgetRepository;
import com.fintrack.category.Category;
import com.fintrack.category.CategoryRepository;
import com.fintrack.transaction.Transaction;
import com.fintrack.transaction.TransactionRepository;
import com.fintrack.transaction.TransactionType;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class FinanceApiTestSupport {
    @Autowired protected MockMvc mvc;
    @Autowired protected ObjectMapper mapper;
    @Autowired protected TransactionRepository repository;
    @Autowired protected CategoryRepository categoryRepository;
    @Autowired protected BudgetRepository budgetRepository;
    @Autowired protected Environment environment;
    protected Category incomeCategory;
    protected Category expenseCategory;

    @BeforeEach
    void resetTestData() {
        String url = environment.getRequiredProperty("spring.datasource.url");
        if (url.startsWith("jdbc:mysql:") && !url.matches(
                "jdbc:mysql://[^/]+/[a-zA-Z0-9_]*_test[a-zA-Z0-9_]*(?:\\?.*)?")) {
            throw new IllegalStateException("MySQL integration tests require a dedicated database containing _test in its name");
        }
        budgetRepository.deleteAll();
        repository.deleteAll();
        categoryRepository.deleteAll();
        incomeCategory = categoryRepository.save(new Category("Salary", TransactionType.INCOME));
        expenseCategory = categoryRepository.save(new Category("Food & Drinks", TransactionType.EXPENSE));
    }

    protected Transaction persist(TransactionType type, String amount, String date) {
        return persist(type, amount, date, type == TransactionType.INCOME ? incomeCategory : expenseCategory);
    }

    protected Transaction persist(TransactionType type, String amount, String date, Category category) {
        return repository.save(new Transaction("Test", new BigDecimal(amount), type, LocalDate.parse(date), category));
    }
}
