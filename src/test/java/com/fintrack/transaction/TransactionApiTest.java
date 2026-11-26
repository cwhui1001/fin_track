package com.fintrack.transaction;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class TransactionApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired TransactionRepository repository;
    @Autowired Environment environment;

    @BeforeEach
    void cleanDatabase() { repository.deleteAll(); }

    private String request(String amount) throws Exception {
        return mapper.writeValueAsString(Map.of("description", " Lunch ", "amount", new BigDecimal(amount),
                "type", "EXPENSE", "transactionDate", "2026-11-07"));
    }

    @Test
    void fullCrudPersistsChangesAndDeletes() throws Exception {
        var created = mvc.perform(post("/api/transactions").contentType("application/json").content(request("12.34")))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.description").value("Lunch"))
                .andExpect(jsonPath("$.amount").value(12.34)).andReturn();
        long id = mapper.readTree(created.getResponse().getContentAsString()).get("id").asLong();
        String path = "/api/transactions/" + id;
        assertThat(created.getResponse().getHeader("Location")).isEqualTo(path);
        mvc.perform(get(path)).andExpect(status().isOk()).andExpect(jsonPath("$.id").value(id));
        mvc.perform(get("/api/transactions")).andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1)).andExpect(jsonPath("$.content[0].id").value(id));
        mvc.perform(put(path).contentType("application/json").content(request("99.99")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.amount").value(99.99));
        assertThat(repository.findById(id).orElseThrow().getAmount()).isEqualByComparingTo("99.99");
        mvc.perform(delete(path)).andExpect(status().isNoContent()).andExpect(content().string(""));
        mvc.perform(get(path)).andExpect(status().isNotFound());
        assertThat(repository.existsById(id)).isFalse();
    }

    @Test
    void paginationHasStableDescendingOrderAndEmptyPages() throws Exception {
        var first = repository.save(new Transaction("First", new BigDecimal("1.00"), TransactionType.INCOME, LocalDate.now()));
        var second = repository.save(new Transaction("Second", new BigDecimal("2.00"), TransactionType.EXPENSE, LocalDate.now()));
        mvc.perform(get("/api/transactions?page=0&size=1")).andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(second.getId()))
                .andExpect(jsonPath("$.totalElements").value(2)).andExpect(jsonPath("$.totalPages").value(2));
        mvc.perform(get("/api/transactions?page=1&size=1"))
                .andExpect(jsonPath("$.content[0].id").value(first.getId()));
        mvc.perform(get("/api/transactions?page=2&size=1"))
                .andExpect(jsonPath("$.content").isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = {"0", "-1", "1.001", "100000000000000000"})
    void rejectsInvalidAmounts(String amount) throws Exception {
        mvc.perform(post("/api/transactions").contentType("application/json").content(request(amount)))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.amount").exists());
        assertThat(repository.count()).isZero();
    }

    @Test
    void rejectsMissingFieldsAndBlankDescriptions() throws Exception {
        mvc.perform(post("/api/transactions").contentType("application/json").content("{}"))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.description").exists())
                .andExpect(jsonPath("$.errors.amount").exists()).andExpect(jsonPath("$.errors.type").exists())
                .andExpect(jsonPath("$.errors.transactionDate").exists());
        mvc.perform(post("/api/transactions").contentType("application/json")
                        .content(request("1.00").replace(" Lunch ", "   ")))
                .andExpect(status().isBadRequest());
        mvc.perform(post("/api/transactions").contentType("application/json")
                        .content(request("1.00").replace(" Lunch ", "x".repeat(256))))
                .andExpect(status().isBadRequest());
    }

    @ParameterizedTest
    @ValueSource(strings = {"{", "null", "{\"type\":\"OTHER\"}", "{\"transactionDate\":\"2026-02-30\"}", "{\"unknown\":1}"})
    void rejectsMalformedBodies(String body) throws Exception {
        mvc.perform(post("/api/transactions").contentType("application/json").content(body))
                .andExpect(status().isBadRequest()).andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"?page=-1", "?size=0", "?size=101", "?page=abc", "/0", "/-1", "/abc"})
    void rejectsInvalidParameters(String suffix) throws Exception {
        mvc.perform(get("/api/transactions" + suffix)).andExpect(status().isBadRequest());
    }

    @Test
    void missingUpdateAndDeleteReturn404AndDoNotInsert() throws Exception {
        mvc.perform(put("/api/transactions/999999").contentType("application/json").content(request("1")))
                .andExpect(status().isNotFound()).andExpect(jsonPath("$.detail").value("Transaction 999999 was not found"));
        mvc.perform(delete("/api/transactions/999999")).andExpect(status().isNotFound());
        assertThat(repository.count()).isZero();
    }

    @Test
    void invalidUpdateDoesNotChangeExistingTransaction() throws Exception {
        var transaction = repository.save(new Transaction("Original", new BigDecimal("5.00"), TransactionType.INCOME, LocalDate.now()));
        mvc.perform(put("/api/transactions/" + transaction.getId()).contentType("application/json").content(request("-1")))
                .andExpect(status().isBadRequest());
        assertThat(repository.findById(transaction.getId()).orElseThrow().getDescription()).isEqualTo("Original");
    }

    @ParameterizedTest
    @ValueSource(strings = {"0.01", "99999999999999999.99"})
    void persistsBoundaryAmountsWithoutRounding(String amount) throws Exception {
        var result = mvc.perform(post("/api/transactions").contentType("application/json").content(request(amount)))
                .andExpect(status().isCreated()).andReturn();
        long id = mapper.readTree(result.getResponse().getContentAsString()).get("id").asLong();
        assertThat(repository.findById(id).orElseThrow().getAmount()).isEqualByComparingTo(amount);
    }

    @Test
    void unsupportedMethodAndMediaTypeReturnStandardErrors() throws Exception {
        mvc.perform(patch("/api/transactions/1").contentType("application/json").content("{}"))
                .andExpect(status().isMethodNotAllowed())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
        mvc.perform(post("/api/transactions").contentType("text/plain").content("invalid"))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(content().contentTypeCompatibleWith("application/problem+json"));
    }

    @Test
    void localOnlyConfigurationIsEnabled() {
        assertThat(environment.getProperty("server.address")).isEqualTo("127.0.0.1");
        assertThat(environment.getProperty("spring.jpa.hibernate.ddl-auto")).isEqualTo("validate");
        assertThat(environment.getProperty("spring.flyway.enabled")).isEqualTo("true");
    }
}
