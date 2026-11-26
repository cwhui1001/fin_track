package com.fintrack.transaction;

import com.fintrack.FinanceApiTestSupport;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TransactionCategoryTest extends FinanceApiTestSupport {
    private String body(String type, Long categoryId) throws Exception {
        return mapper.writeValueAsString(Map.of("description", "Test", "amount", "12.50", "type", type,
                "transactionDate", "2026-11-07", "categoryId", categoryId));
    }

    @Test
    void mismatchedIncomeAndExpenseCategoriesAreRejected() throws Exception {
        mvc.perform(post("/api/transactions").contentType("application/json")
                .content(body("INCOME", expenseCategory.getId()))).andExpect(status().isBadRequest());
        mvc.perform(post("/api/transactions").contentType("application/json")
                .content(body("EXPENSE", incomeCategory.getId()))).andExpect(status().isBadRequest());
        assertThat(repository.count()).isZero();
    }

    @Test
    void missingCategoryReturns404() throws Exception {
        mvc.perform(post("/api/transactions").contentType("application/json").content(body("EXPENSE", 999999L)))
                .andExpect(status().isNotFound());
    }

    @Test
    void filtersCombineCategoryTypeAndInclusiveDateBounds() throws Exception {
        persist(TransactionType.EXPENSE, "1", "2026-10-31");
        var first = persist(TransactionType.EXPENSE, "2", "2026-11-01");
        var last = persist(TransactionType.EXPENSE, "3", "2026-11-30");
        persist(TransactionType.EXPENSE, "4", "2026-12-01");
        persist(TransactionType.INCOME, "5", "2026-11-07");
        String path = "/api/transactions?categoryId=" + expenseCategory.getId()
                + "&type=EXPENSE&fromDate=2026-11-01&toDate=2026-11-30&size=1";
        mvc.perform(get(path)).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].id").value(last.getId()))
                .andExpect(jsonPath("$.content[0].category.id").value(expenseCategory.getId()));
        mvc.perform(get(path + "&page=1")).andExpect(jsonPath("$.content[0].id").value(first.getId()));
    }

    @Test
    void mismatchedUpdateDoesNotChangeExistingData() throws Exception {
        var transaction = persist(TransactionType.EXPENSE, "20", "2026-11-07");
        mvc.perform(put("/api/transactions/" + transaction.getId()).contentType("application/json")
                .content(body("INCOME", expenseCategory.getId()))).andExpect(status().isBadRequest());
        assertThat(repository.findById(transaction.getId()).orElseThrow().getAmount()).isEqualByComparingTo("20");
    }

    @ParameterizedTest
    @ValueSource(strings = {"?categoryId=0", "?categoryId=-1", "?type=OTHER", "?fromDate=bad",
            "?fromDate=2026-12-01&toDate=2026-11-01", "?fromDate=0999-01-01"})
    void rejectsInvalidFilters(String suffix) throws Exception {
        mvc.perform(get("/api/transactions" + suffix)).andExpect(status().isBadRequest());
    }
}
