package com.fintrack.transaction;

import com.fintrack.FinanceApiTestSupport;
import com.fintrack.category.Category;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TransactionSearchSortTest extends FinanceApiTestSupport {
    private Transaction item(String description, String amount, String date) {
        return repository.save(new Transaction(description, new BigDecimal(amount), TransactionType.EXPENSE,
                LocalDate.parse(date), expenseCategory));
    }

    @Test
    void searchesDescriptionsAcrossPagesCaseInsensitivelyAndKeepsOwnership() throws Exception {
        var first = item("Morning Coffee", "5", "2026-11-01");
        var second = item("Evening coffee", "8", "2026-11-02");
        item("Lunch", "15", "2026-11-03");
        var other = createUser("Other", "other-search@example.test");
        var category = categoryRepository.save(new Category("Food", TransactionType.EXPENSE, other));
        repository.save(new Transaction("Coffee private", new BigDecimal("999"), TransactionType.EXPENSE,
                LocalDate.of(2026, 11, 7), category));
        mvc.perform(get("/api/transactions").param("search", " COFFEE ").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.content[0].id").value(second.getId()));
        mvc.perform(get("/api/transactions").param("search", "coffee").param("size", "1").param("page", "1"))
                .andExpect(jsonPath("$.content[0].id").value(first.getId()));
    }

    @Test
    void searchTreatsSqlWildcardsAsLiteralText() throws Exception {
        var literal = item("50%_discount", "1", "2026-11-01");
        item("50XXdiscount", "2", "2026-11-01");
        mvc.perform(get("/api/transactions").param("search", "%_")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(literal.getId()));
    }

    @Test
    void sortsAcrossDatasetByAmountAndDateWithStableTies() throws Exception {
        var cheap = item("Cheap", "5", "2026-11-30");
        var expensive = item("Expensive", "100", "2026-11-01");
        mvc.perform(get("/api/transactions").param("sortBy", "amount").param("direction", "ASC").param("size", "1"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.content[0].id").value(cheap.getId()));
        mvc.perform(get("/api/transactions").param("sortBy", "amount").param("direction", "DESC").param("size", "1"))
                .andExpect(jsonPath("$.content[0].id").value(expensive.getId()));
        mvc.perform(get("/api/transactions").param("sortBy", "date").param("direction", "DESC").param("size", "1"))
                .andExpect(jsonPath("$.content[0].id").value(cheap.getId()));
    }

    @Test
    void searchCombinesWithCategoryTypeAndInclusiveDateFilters() throws Exception {
        item("Coffee", "5", "2026-10-31");
        var matching = item("Coffee", "8", "2026-11-30");
        item("Coffee", "9", "2026-12-01");
        mvc.perform(get("/api/transactions").param("search", "coffee").param("type", "EXPENSE")
                        .param("categoryId", expenseCategory.getId().toString())
                        .param("fromDate", "2026-11-01").param("toDate", "2026-11-30"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(matching.getId()));
    }

    @Test
    void rejectsUnlistedSortFieldsInvalidDirectionsAndLongSearches() throws Exception {
        mvc.perform(get("/api/transactions").param("sortBy", "owner.email")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/transactions").param("direction", "INVALID")).andExpect(status().isBadRequest());
        mvc.perform(get("/api/transactions").param("search", "x".repeat(256))).andExpect(status().isBadRequest());
    }
}
