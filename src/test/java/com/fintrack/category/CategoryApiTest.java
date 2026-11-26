package com.fintrack.category;

import com.fintrack.FinanceApiTestSupport;
import com.fintrack.budget.Budget;
import com.fintrack.transaction.TransactionType;
import java.math.BigDecimal;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class CategoryApiTest extends FinanceApiTestSupport {
    private String body(String name, String type) throws Exception {
        return mapper.writeValueAsString(Map.of("name", name, "type", type));
    }

    @Test
    void categoryCrudAndTypeFilter() throws Exception {
        var result = mvc.perform(post("/api/categories").contentType("application/json").content(body(" Travel ", "EXPENSE")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.name").value("Travel")).andReturn();
        long id = mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        String path = "/api/categories/" + id;
        assertThat(result.getResponse().getHeader("Location")).isEqualTo(path);
        mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.type").value("EXPENSE"));
        mvc.perform(get("/api/categories?type=INCOME")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1)).andExpect(jsonPath("$[0].id").value(incomeCategory.getId()));
        mvc.perform(put(path).contentType("application/json").content(body("Consulting", "INCOME")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.name").value("Consulting"));
        mvc.perform(delete(path)).andExpect(status().isNoContent());
        mvc.perform(get(path)).andExpect(status().isNotFound());
    }

    @Test
    void duplicateNamesAreTrimmedAndCaseInsensitiveWithinType() throws Exception {
        mvc.perform(post("/api/categories").contentType("application/json").content(body(" SALARY ", "INCOME")))
                .andExpect(status().isConflict());
        mvc.perform(post("/api/categories").contentType("application/json").content(body("Salary", "EXPENSE")))
                .andExpect(status().isCreated());
        mvc.perform(put("/api/categories/" + expenseCategory.getId()).contentType("application/json")
                .content(body("Salary", "EXPENSE"))).andExpect(status().isConflict());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{}", "{\"name\":\" \",\"type\":\"EXPENSE\"}", "{\"name\":\"Test\",\"type\":\"OTHER\"}"})
    void invalidBodiesReturn400(String json) throws Exception {
        mvc.perform(post("/api/categories").contentType("application/json").content(json)).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsLongNames() throws Exception {
        mvc.perform(post("/api/categories").contentType("application/json").content(body("x".repeat(101), "EXPENSE")))
                .andExpect(status().isBadRequest());
    }

    @Test
    void usedCategoryCannotBeDeletedOrChangeTypeButCanBeRenamed() throws Exception {
        persist(TransactionType.EXPENSE, "20.00", "2026-11-07");
        String path = "/api/categories/" + expenseCategory.getId();
        mvc.perform(delete(path)).andExpect(status().isConflict());
        mvc.perform(put(path).contentType("application/json").content(body("Food", "INCOME")))
                .andExpect(status().isConflict());
        mvc.perform(put(path).contentType("application/json").content(body("Food", "EXPENSE")))
                .andExpect(status().isOk());
        assertThat(repository.count()).isEqualTo(1);
    }

    @Test
    void categoryWithBudgetCannotBeDeletedOrChangeType() throws Exception {
        budgetRepository.save(new Budget(expenseCategory, 2026, 11, new BigDecimal("100")));
        String path = "/api/categories/" + expenseCategory.getId();
        mvc.perform(delete(path)).andExpect(status().isConflict());
        mvc.perform(put(path).contentType("application/json").content(body("Food", "INCOME")))
                .andExpect(status().isConflict());
    }

    @Test
    void missingUpdateAndDeleteReturn404() throws Exception {
        mvc.perform(put("/api/categories/999999").contentType("application/json").content(body("Food", "EXPENSE")))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/categories/999999")).andExpect(status().isNotFound());
    }

    @ParameterizedTest
    @ValueSource(strings = {"/0", "/-1", "/abc", "?type=OTHER"})
    void invalidParametersReturn400(String suffix) throws Exception {
        mvc.perform(get("/api/categories" + suffix)).andExpect(status().isBadRequest());
    }
}
