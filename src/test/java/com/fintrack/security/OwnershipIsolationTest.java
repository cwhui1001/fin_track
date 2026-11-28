package com.fintrack.security;

import com.fintrack.FinanceApiTestSupport;
import com.fintrack.budget.Budget;
import com.fintrack.category.Category;
import com.fintrack.transaction.Transaction;
import com.fintrack.transaction.TransactionType;
import com.fintrack.user.User;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class OwnershipIsolationTest extends FinanceApiTestSupport {
    private User other;
    private Category otherIncome;
    private Category otherExpense;
    private Transaction otherTransaction;
    private Budget otherBudget;

    @BeforeEach
    void otherUsersData() {
        other = createUser("Other", "other@example.test");
        otherIncome = categoryRepository.save(new Category("Salary", TransactionType.INCOME, other));
        otherExpense = categoryRepository.save(new Category("Food & Drinks", TransactionType.EXPENSE, other));
        otherTransaction = persist(TransactionType.EXPENSE, "800", "2026-11-07", otherExpense);
        persist(TransactionType.INCOME, "900", "2026-11-07", otherIncome);
        otherBudget = budgetRepository.save(new Budget(otherExpense, 2026, 11, new BigDecimal("1000")));
    }

    @Test
    void cannotReadReplaceOrDeleteAnotherUsersTransaction() throws Exception {
        String path = "/api/transactions/" + otherTransaction.getId();
        mvc.perform(get(path)).andExpect(status().isNotFound());
        mvc.perform(put(path).contentType("application/json").content(mapper.writeValueAsString(Map.of(
                "description", "Hijack", "amount", 1, "type", "EXPENSE", "transactionDate", "2026-11-07",
                "categoryId", expenseCategory.getId())))).andExpect(status().isNotFound());
        mvc.perform(delete(path)).andExpect(status().isNotFound());
        assertThat(repository.findById(otherTransaction.getId()).orElseThrow().getAmount()).isEqualByComparingTo("800");
    }

    @Test
    void cannotReadReplaceOrDeleteAnotherUsersCategory() throws Exception {
        String path = "/api/categories/" + otherExpense.getId();
        mvc.perform(get(path)).andExpect(status().isNotFound());
        mvc.perform(put(path).contentType("application/json")
                .content("{\"name\":\"Hijack\",\"type\":\"EXPENSE\"}")).andExpect(status().isNotFound());
        mvc.perform(delete(path)).andExpect(status().isNotFound());
        assertThat(categoryRepository.findById(otherExpense.getId()).orElseThrow().getName()).isEqualTo("Food & Drinks");
    }

    @Test
    void cannotReadReplaceOrDeleteAnotherUsersBudget() throws Exception {
        String path = "/api/budgets/" + otherBudget.getId();
        mvc.perform(get(path)).andExpect(status().isNotFound());
        mvc.perform(put(path).contentType("application/json").content(mapper.writeValueAsString(Map.of(
                "categoryId", expenseCategory.getId(), "year", 2026, "month", 11, "limitAmount", 1))))
                .andExpect(status().isNotFound());
        mvc.perform(delete(path)).andExpect(status().isNotFound());
        assertThat(budgetRepository.findById(otherBudget.getId()).orElseThrow().getLimitAmount()).isEqualByComparingTo("1000");
    }

    @Test
    void cannotAssignAnotherUsersCategoryToTransactionsOrBudgets() throws Exception {
        mvc.perform(post("/api/transactions").contentType("application/json")
                .content(mapper.writeValueAsString(Map.of("description", "Hijack", "amount", 1, "type", "EXPENSE",
                        "transactionDate", "2026-11-07", "categoryId", otherExpense.getId()))))
                .andExpect(status().isNotFound());
        mvc.perform(post("/api/budgets").contentType("application/json")
                .content(mapper.writeValueAsString(Map.of("categoryId", otherExpense.getId(),
                        "year", 2026, "month", 11, "limitAmount", 100))))
                .andExpect(status().isNotFound());
        var own = persist(TransactionType.EXPENSE, "5", "2026-11-07");
        mvc.perform(put("/api/transactions/" + own.getId()).contentType("application/json")
                .content(mapper.writeValueAsString(Map.of("description", "Hijack", "amount", 1, "type", "EXPENSE",
                        "transactionDate", "2026-11-07", "categoryId", otherExpense.getId()))))
                .andExpect(status().isNotFound());
    }

    @Test
    void listsAndFiltersNeverReturnOtherUsersRecords() throws Exception {
        mvc.perform(get("/api/transactions")).andExpect(jsonPath("$.content").isEmpty());
        mvc.perform(get("/api/budgets")).andExpect(jsonPath("$.content").isEmpty());
        mvc.perform(get("/api/categories")).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/api/transactions?categoryId=" + otherExpense.getId())).andExpect(jsonPath("$.content").isEmpty());
        mvc.perform(get("/api/budgets?categoryId=" + otherExpense.getId())).andExpect(jsonPath("$.content").isEmpty());
        authenticatedMvc(other).perform(get("/api/transactions")).andExpect(jsonPath("$.totalElements").value(2));
    }

    @Test
    void allDashboardCalculationsAndBudgetProgressAreScopedToCurrentUser() throws Exception {
        persist(TransactionType.INCOME, "100", "2026-11-01");
        persist(TransactionType.EXPENSE, "40", "2026-11-30");
        budgetRepository.save(new Budget(expenseCategory, 2026, 11, new BigDecimal("50")));
        mvc.perform(get("/api/dashboard/summary?year=2026&month=11&userId=" + other.getId()))
                .andExpect(jsonPath("$.totalIncome").value(100)).andExpect(jsonPath("$.totalExpenses").value(40))
                .andExpect(jsonPath("$.netBalance").value(60)).andExpect(jsonPath("$.monthlyIncome").value(100))
                .andExpect(jsonPath("$.monthlyExpenses").value(40)).andExpect(jsonPath("$.savingsRate").value(60));
        mvc.perform(get("/api/dashboard/monthly?year=2026")).andExpect(jsonPath("$[10].income").value(100))
                .andExpect(jsonPath("$[10].expenses").value(40));
        mvc.perform(get("/api/dashboard/spending-by-category?year=2026&month=11"))
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].categoryId").value(expenseCategory.getId()))
                .andExpect(jsonPath("$[0].spentAmount").value(40));
        mvc.perform(get("/api/dashboard/recent-transactions")).andExpect(jsonPath("$.totalElements").value(2));
        mvc.perform(get("/api/dashboard/budget-progress?year=2026&month=11"))
                .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].spentAmount").value(40))
                .andExpect(jsonPath("$.content[0].remainingAmount").value(10)).andExpect(jsonPath("$.content[0].status").value("WARNING"));
        authenticatedMvc(other).perform(get("/api/dashboard/summary?year=2026&month=11"))
                .andExpect(jsonPath("$.totalIncome").value(900)).andExpect(jsonPath("$.totalExpenses").value(800));
    }

    @Test
    void categoryUniquenessIsPerOwnerAndCreationDoesNotAcceptOwnerIds() throws Exception {
        authenticatedMvc(other).perform(post("/api/categories").contentType("application/json")
                .content("{\"name\":\"Travel\",\"type\":\"EXPENSE\"}")).andExpect(status().isCreated());
        mvc.perform(post("/api/categories").contentType("application/json")
                .content("{\"name\":\"Travel\",\"type\":\"EXPENSE\"}")).andExpect(status().isCreated());
        mvc.perform(post("/api/categories").contentType("application/json").content(mapper.writeValueAsString(Map.of(
                "name", "Injected", "type", "EXPENSE", "userId", other.getId())))).andExpect(status().isBadRequest());
    }

    @Test
    void legacyRecordsAreQuarantinedAndNotClaimedByRegistration() throws Exception {
        Category legacy = categoryRepository.save(new Category("Legacy expense", TransactionType.EXPENSE, null));
        Transaction legacyTransaction = repository.save(new Transaction("Legacy", new BigDecimal("123.45"),
                TransactionType.EXPENSE, LocalDate.of(2026, 11, 7), legacy));
        Budget legacyBudget = budgetRepository.save(new Budget(legacy, 2026, 11, new BigDecimal("500")));
        mvc.perform(get("/api/categories/" + legacy.getId())).andExpect(status().isNotFound());
        mvc.perform(get("/api/transactions/" + legacyTransaction.getId())).andExpect(status().isNotFound());
        mvc.perform(get("/api/budgets/" + legacyBudget.getId())).andExpect(status().isNotFound());
        mvc.perform(get("/api/dashboard/summary?year=2026&month=11")).andExpect(jsonPath("$.totalExpenses").value(0));
        anonymousMvc.perform(post("/api/v1/auth/register").with(csrf()).contentType("application/json")
                .content(mapper.writeValueAsString(Map.of("name", "New", "email", "new@example.test", "password", TEST_PASSWORD))))
                .andExpect(status().isCreated());
        var newUser = userRepository.findByEmail("new@example.test").orElseThrow();
        authenticatedMvc(newUser).perform(get("/api/categories")).andExpect(jsonPath("$.length()").value(13));
        authenticatedMvc(newUser).perform(get("/api/dashboard/summary?year=2026&month=11"))
                .andExpect(jsonPath("$.totalExpenses").value(0));
        assertThat(categoryRepository.findById(legacy.getId()).orElseThrow().getOwner()).isNull();
        assertThat(repository.findById(legacyTransaction.getId()).orElseThrow().getOwner()).isNull();
        assertThat(budgetRepository.findById(legacyBudget.getId()).orElseThrow().getOwner()).isNull();
        assertThat(repository.findById(legacyTransaction.getId()).orElseThrow().getAmount()).isEqualByComparingTo("123.45");
    }

    @ParameterizedTest
    @ValueSource(strings = {"/api/categories/", "/api/transactions/", "/api/budgets/"})
    void nonexistentAndForeignIdsHaveTheSame404Status(String path) throws Exception {
        mvc.perform(get(path + "99999999")).andExpect(status().isNotFound()).andExpect(jsonPath("$.status").value(404));
    }
}
