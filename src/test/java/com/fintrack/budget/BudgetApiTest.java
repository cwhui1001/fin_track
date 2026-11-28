package com.fintrack.budget;

import com.fintrack.FinanceApiTestSupport;
import com.fintrack.category.Category;
import com.fintrack.transaction.TransactionType;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class BudgetApiTest extends FinanceApiTestSupport {
    private String body(Long categoryId, int year, int month, String limit) throws Exception {
        return mapper.writeValueAsString(Map.of("categoryId", categoryId, "year", year, "month", month,
                "limitAmount", new BigDecimal(limit)));
    }

    @Test
    void fullCrudWithZeroSpendingAndPagination() throws Exception {
        var created = mvc.perform(post("/api/budgets").contentType("application/json")
                .content(body(expenseCategory.getId(), 2026, 11, "100.00")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.spentAmount").value(0))
                .andExpect(jsonPath("$.remainingAmount").value(100)).andExpect(jsonPath("$.utilizationPercentage").value(0))
                .andExpect(jsonPath("$.status").value("NORMAL")).andReturn();
        long id = mapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        String path = "/api/budgets/" + id;
        assertThat(created.getResponse().getHeader("Location")).isEqualTo(path);
        mvc.perform(get(path)).andExpect(status().isOk());
        mvc.perform(get("/api/budgets?year=2026&month=11&categoryId=" + expenseCategory.getId() + "&size=1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(id));
        mvc.perform(get("/api/budgets?year=2025")).andExpect(jsonPath("$.content").isEmpty());
        mvc.perform(put(path).contentType("application/json").content(body(expenseCategory.getId(), 2026, 12, "200")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.month").value(12))
                .andExpect(jsonPath("$.limitAmount").value(200));
        mvc.perform(delete(path)).andExpect(status().isNoContent());
        mvc.perform(get(path)).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @CsvSource({"0,NORMAL,0", "79.99,NORMAL,79.99", "80,WARNING,80", "99.99,WARNING,99.99",
            "100,WARNING,100", "100.01,EXCEEDED,100.01", "150,EXCEEDED,150"})
    void calculatesExactThresholds(String spent, String expectedStatus, String percentage) throws Exception {
        if (!spent.equals("0")) persist(TransactionType.EXPENSE, spent, "2026-11-01");
        mvc.perform(post("/api/budgets").contentType("application/json")
                .content(body(expenseCategory.getId(), 2026, 11, "100")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value(expectedStatus))
                .andExpect(jsonPath("$.spentAmount").value(new BigDecimal(spent).doubleValue()))
                .andExpect(jsonPath("$.remainingAmount").value(new BigDecimal("100").subtract(new BigDecimal(spent)).doubleValue()))
                .andExpect(jsonPath("$.utilizationPercentage").value(new BigDecimal(percentage).doubleValue()));
    }

    @Test
    void statusUsesExactAmountsRatherThanRoundedPercentages() throws Exception {
        persist(TransactionType.EXPENSE, "7999.99", "2026-11-01");
        mvc.perform(post("/api/budgets").contentType("application/json")
                .content(body(expenseCategory.getId(), 2026, 11, "10000")))
                .andExpect(jsonPath("$.utilizationPercentage").value(80))
                .andExpect(jsonPath("$.status").value("NORMAL"));
    }

    @Test
    void spendingIncludesOnlyMatchingCategoryAndMonthAndTracksEditsAndDeletions() throws Exception {
        var other = categoryRepository.save(new Category("Travel", TransactionType.EXPENSE, user));
        persist(TransactionType.EXPENSE, "10", "2026-10-31");
        var first = persist(TransactionType.EXPENSE, "20", "2026-11-01");
        persist(TransactionType.EXPENSE, "30", "2026-11-30");
        persist(TransactionType.EXPENSE, "40", "2026-12-01");
        persist(TransactionType.EXPENSE, "50", "2026-11-07", other);
        persist(TransactionType.INCOME, "500", "2026-11-07");
        var budget = budgetRepository.save(new Budget(expenseCategory, 2026, 11, new BigDecimal("100")));
        String path = "/api/budgets/" + budget.getId();
        mvc.perform(get(path)).andExpect(jsonPath("$.spentAmount").value(50));
        String update = mapper.writeValueAsString(Map.of("description", "Moved", "amount", 20,
                "type", "EXPENSE", "transactionDate", "2026-11-01", "categoryId", other.getId()));
        mvc.perform(put("/api/transactions/" + first.getId()).contentType("application/json").content(update))
                .andExpect(status().isOk());
        mvc.perform(get(path)).andExpect(jsonPath("$.spentAmount").value(30));
        for (var transaction : repository.findAll()) repository.delete(transaction);
        mvc.perform(get(path)).andExpect(jsonPath("$.spentAmount").value(0));
    }

    @Test
    void duplicateBudgetsAreRejectedOnCreateAndUpdate() throws Exception {
        budgetRepository.save(new Budget(expenseCategory, 2026, 11, new BigDecimal("100")));
        mvc.perform(post("/api/budgets").contentType("application/json")
                .content(body(expenseCategory.getId(), 2026, 11, "200"))).andExpect(status().isConflict());
        var december = budgetRepository.save(new Budget(expenseCategory, 2026, 12, new BigDecimal("100")));
        mvc.perform(put("/api/budgets/" + december.getId()).contentType("application/json")
                .content(body(expenseCategory.getId(), 2026, 11, "200"))).andExpect(status().isConflict());
        mvc.perform(put("/api/budgets/" + december.getId()).contentType("application/json")
                .content(body(expenseCategory.getId(), 2026, 12, "200"))).andExpect(status().isOk());
    }

    @Test
    void incomeAndMissingCategoriesAreRejected() throws Exception {
        mvc.perform(post("/api/budgets").contentType("application/json")
                .content(body(incomeCategory.getId(), 2026, 11, "100"))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/budgets").contentType("application/json")
                .content(body(999999L, 2026, 11, "100"))).andExpect(status().isNotFound());
        assertThat(budgetRepository.count()).isZero();
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "1.001", "100000000000000000"})
    void rejectsInvalidLimits(String amount) throws Exception {
        mvc.perform(post("/api/budgets").contentType("application/json")
                .content(body(expenseCategory.getId(), 2026, 11, amount))).andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @CsvSource({"999,11", "10000,11", "2026,0", "2026,13"})
    void rejectsInvalidPeriods(int year, int month) throws Exception {
        mvc.perform(post("/api/budgets").contentType("application/json")
                .content(body(expenseCategory.getId(), year, month, "100"))).andExpect(status().isBadRequest());
    }

    @Test
    void missingFieldsAndMissingResourcesReturnExpectedErrors() throws Exception {
        mvc.perform(post("/api/budgets").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.categoryId").exists())
                .andExpect(jsonPath("$.errors.year").exists()).andExpect(jsonPath("$.errors.month").exists())
                .andExpect(jsonPath("$.errors.limitAmount").exists());
        mvc.perform(get("/api/budgets/999999")).andExpect(status().isNotFound());
        mvc.perform(put("/api/budgets/999999").contentType("application/json")
                .content(body(expenseCategory.getId(), 2026, 11, "100"))).andExpect(status().isNotFound());
        mvc.perform(delete("/api/budgets/999999")).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"?page=-1", "?size=101", "?year=999", "?month=13", "?categoryId=0", "/-1"})
    void rejectsInvalidParameters(String suffix) throws Exception {
        mvc.perform(get("/api/budgets" + suffix)).andExpect(status().isBadRequest());
    }
}
