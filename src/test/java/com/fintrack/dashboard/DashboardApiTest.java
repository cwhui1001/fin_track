package com.fintrack.dashboard;

import com.fintrack.FinanceApiTestSupport;
import com.fintrack.budget.Budget;
import com.fintrack.category.Category;
import com.fintrack.transaction.TransactionType;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class DashboardApiTest extends FinanceApiTestSupport {
    @Test
    void summarySeparatesLifetimeTotalsFromSelectedMonth() throws Exception {
        persist(TransactionType.INCOME, "1000", "2026-10-31");
        persist(TransactionType.INCOME, "3000", "2026-11-01");
        persist(TransactionType.EXPENSE, "1000", "2026-11-30");
        persist(TransactionType.EXPENSE, "200", "2026-12-01");
        mvc.perform(get("/api/dashboard/summary?year=2026&month=11")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(4000)).andExpect(jsonPath("$.totalExpenses").value(1200))
                .andExpect(jsonPath("$.netBalance").value(2800)).andExpect(jsonPath("$.monthlyIncome").value(3000))
                .andExpect(jsonPath("$.monthlyExpenses").value(1000)).andExpect(jsonPath("$.monthlySavings").value(2000))
                .andExpect(jsonPath("$.savingsRate").value(66.67));
    }

    @Test
    void emptyDashboardReturnsZerosEmptyListsAndUnavailableSavingsRate() throws Exception {
        mvc.perform(get("/api/dashboard/summary?year=2026&month=11")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalIncome").value(0)).andExpect(jsonPath("$.totalExpenses").value(0))
                .andExpect(jsonPath("$.netBalance").value(0)).andExpect(jsonPath("$.monthlySavings").value(0))
                .andExpect(jsonPath("$.savingsRate").value(nullValue()));
        mvc.perform(get("/api/dashboard/monthly?year=2026")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(12)).andExpect(jsonPath("$[0].income").value(0))
                .andExpect(jsonPath("$[11].savingsRate").value(nullValue()));
        mvc.perform(get("/api/dashboard/spending-by-category?year=2026&month=11")).andExpect(jsonPath("$").isEmpty());
        mvc.perform(get("/api/dashboard/recent-transactions")).andExpect(jsonPath("$.content").isEmpty());
        mvc.perform(get("/api/dashboard/budget-progress?year=2026&month=11")).andExpect(jsonPath("$.content").isEmpty());
    }

    @Test
    void zeroIncomeHasUnavailableRateAndNegativeSavings() throws Exception {
        persist(TransactionType.EXPENSE, "50", "2026-11-07");
        mvc.perform(get("/api/dashboard/summary?year=2026&month=11"))
                .andExpect(jsonPath("$.monthlySavings").value(-50))
                .andExpect(jsonPath("$.savingsRate").value(nullValue()));
    }

    @Test
    void spendingAboveIncomeProducesNegativeSavingsRate() throws Exception {
        persist(TransactionType.INCOME, "100", "2026-11-07");
        persist(TransactionType.EXPENSE, "150", "2026-11-07");
        mvc.perform(get("/api/dashboard/summary?year=2026&month=11"))
                .andExpect(jsonPath("$.monthlySavings").value(-50)).andExpect(jsonPath("$.savingsRate").value(-50));
    }

    @Test
    void monthlySeriesIncludesLeapDayAndExcludesAdjacentYears() throws Exception {
        persist(TransactionType.INCOME, "999", "2023-12-31");
        persist(TransactionType.INCOME, "10", "2024-01-01");
        persist(TransactionType.EXPENSE, "25", "2024-02-29");
        persist(TransactionType.INCOME, "30", "2024-03-01");
        persist(TransactionType.INCOME, "40", "2024-12-31");
        persist(TransactionType.EXPENSE, "999", "2025-01-01");
        mvc.perform(get("/api/dashboard/monthly?year=2024")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(12))
                .andExpect(jsonPath("$[0].income").value(10))
                .andExpect(jsonPath("$[1].expenses").value(25))
                .andExpect(jsonPath("$[1].income").value(0))
                .andExpect(jsonPath("$[2].income").value(30))
                .andExpect(jsonPath("$[11].income").value(40))
                .andExpect(jsonPath("$[11].expenses").value(0));
        mvc.perform(get("/api/dashboard/summary?year=2024&month=2"))
                .andExpect(jsonPath("$.monthlyExpenses").value(25));
    }

    @Test
    void categorySpendingUsesOnlySelectedMonthExpenses() throws Exception {
        var travel = categoryRepository.save(new Category("Travel", TransactionType.EXPENSE, user));
        persist(TransactionType.EXPENSE, "25", "2026-11-01");
        persist(TransactionType.EXPENSE, "75", "2026-11-30", travel);
        persist(TransactionType.EXPENSE, "900", "2026-10-31", travel);
        persist(TransactionType.INCOME, "1000", "2026-11-07");
        mvc.perform(get("/api/dashboard/spending-by-category?year=2026&month=11")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].categoryId").value(travel.getId()))
                .andExpect(jsonPath("$[0].spentAmount").value(75))
                .andExpect(jsonPath("$[0].percentage").value(75))
                .andExpect(jsonPath("$[1].percentage").value(25));
    }

    @Test
    void recentTransactionsSortByTransactionDateThenIdAndSupportFilters() throws Exception {
        var newestDate = persist(TransactionType.EXPENSE, "1", "2026-11-30");
        persist(TransactionType.EXPENSE, "2", "2026-11-01");
        var tie = persist(TransactionType.EXPENSE, "3", "2026-11-30");
        persist(TransactionType.INCOME, "4", "2026-12-01");
        String query = "?categoryId=" + expenseCategory.getId()
                + "&type=EXPENSE&fromDate=2026-11-01&toDate=2026-11-30&size=1";
        mvc.perform(get("/api/dashboard/recent-transactions" + query)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(3)).andExpect(jsonPath("$.content[0].id").value(tie.getId()));
        mvc.perform(get("/api/dashboard/recent-transactions" + query + "&page=1"))
                .andExpect(jsonPath("$.content[0].id").value(newestDate.getId()));
    }

    @Test
    void budgetProgressReusesRealBudgetCalculations() throws Exception {
        persist(TransactionType.EXPENSE, "85", "2026-11-07");
        budgetRepository.save(new Budget(expenseCategory, 2026, 11, new BigDecimal("100")));
        budgetRepository.save(new Budget(expenseCategory, 2026, 12, new BigDecimal("100")));
        mvc.perform(get("/api/dashboard/budget-progress?year=2026&month=11")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].spentAmount").value(85))
                .andExpect(jsonPath("$.content[0].remainingAmount").value(15))
                .andExpect(jsonPath("$.content[0].status").value("WARNING"));
    }

    @Test
    void omittedPeriodsUseCurrentServerMonthAndYear() throws Exception {
        mvc.perform(get("/api/dashboard/summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$.year").value(java.time.YearMonth.now().getYear()))
                .andExpect(jsonPath("$.month").value(java.time.YearMonth.now().getMonthValue()));
        mvc.perform(get("/api/dashboard/monthly")).andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(12));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/summary?month=0", "/summary?month=13", "/summary?year=999",
            "/monthly?year=10000", "/spending-by-category?month=abc", "/budget-progress?size=101",
            "/recent-transactions?size=0", "/recent-transactions?fromDate=2026-12-01&toDate=2026-11-01"})
    void invalidFiltersReturn400(String path) throws Exception {
        mvc.perform(get("/api/dashboard" + path)).andExpect(status().isBadRequest());
    }
}
