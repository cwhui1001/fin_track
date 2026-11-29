package com.fintrack;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fintrack.budget.BudgetRepository;
import com.fintrack.category.Category;
import com.fintrack.category.CategoryRepository;
import com.fintrack.security.SecurityUser;
import com.fintrack.transaction.Transaction;
import com.fintrack.transaction.TransactionRepository;
import com.fintrack.transaction.TransactionType;
import com.fintrack.user.User;
import com.fintrack.user.UserRepository;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class FinanceApiTestSupport {
    protected static final String TEST_PASSWORD = "Aa!9" + UUID.randomUUID();
    private static final String TEST_HASH = new BCryptPasswordEncoder(4).encode(TEST_PASSWORD);
    @Autowired protected com.fintrack.savings.SavingsGoalRepository goalRepository;
    @Autowired protected ObjectMapper mapper;
    @Autowired protected TransactionRepository repository;
    @Autowired protected CategoryRepository categoryRepository;
    @Autowired protected BudgetRepository budgetRepository;
    @Autowired protected UserRepository userRepository;
    @Autowired protected Environment environment;
    @Autowired protected WebApplicationContext applicationContext;
    protected MockMvc mvc;
    protected MockMvc anonymousMvc;
    protected User user;
    protected Category incomeCategory;
    protected Category expenseCategory;

    @BeforeEach
    void resetTestData() {
        String url = environment.getRequiredProperty("spring.datasource.url");
        if (url.startsWith("jdbc:mysql:") && !url.matches(
                "jdbc:mysql://[^/]+/[a-zA-Z0-9_]*_test[a-zA-Z0-9_]*(?:\\?.*)?")) {
            throw new IllegalStateException("MySQL integration tests require a dedicated database containing _test in its name");
        }
        goalRepository.deleteAll();
        budgetRepository.deleteAll();
        repository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();
        user = createUser("Owner", "owner@example.test");
        incomeCategory = categoryRepository.save(new Category("Salary", TransactionType.INCOME, user));
        expenseCategory = categoryRepository.save(new Category("Food & Drinks", TransactionType.EXPENSE, user));
        anonymousMvc = MockMvcBuilders.webAppContextSetup(applicationContext).apply(springSecurity()).build();
        mvc = authenticatedMvc(user);
    }

    protected User createUser(String name, String email) {
        return userRepository.saveAndFlush(new User(name, email, TEST_HASH));
    }

    protected MockMvc authenticatedMvc(User owner) {
        SecurityUser principal = new SecurityUser(owner);
        var authentication = UsernamePasswordAuthenticationToken.authenticated(
                principal, null, principal.getAuthorities());
        return MockMvcBuilders.webAppContextSetup(applicationContext).apply(springSecurity())
                .defaultRequest(get("/").with(authentication(authentication)).with(csrf())).build();
    }

    protected Transaction persist(TransactionType type, String amount, String date) {
        return persist(type, amount, date, type == TransactionType.INCOME ? incomeCategory : expenseCategory);
    }

    protected Transaction persist(TransactionType type, String amount, String date, Category category) {
        return repository.save(new Transaction("Test", new BigDecimal(amount), type, LocalDate.parse(date), category));
    }
}
