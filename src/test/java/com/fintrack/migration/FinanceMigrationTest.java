package com.fintrack.migration;

import java.math.BigDecimal;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import static org.assertj.core.api.Assertions.*;

class FinanceMigrationTest {
    @Test
    void upgradesV1WithoutLosingDataAndEnforcesRelationshipsAndUniqueness() {
        String mysqlUrl = System.getenv("MIGRATION_TEST_DB_URL");
        String url = mysqlUrl == null ? "jdbc:h2:mem:migration_" + UUID.randomUUID()
                + ";MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE" : mysqlUrl;
        if (mysqlUrl != null && !url.matches("jdbc:mysql://[^/]+/[a-zA-Z0-9_]*_test[a-zA-Z0-9_]*(?:\\?.*)?")) {
            throw new IllegalStateException("Migration tests require a dedicated empty MySQL _test database");
        }
        var source = new DriverManagerDataSource(url, mysqlUrl == null ? "sa" : System.getenv("TEST_DB_USERNAME"),
                mysqlUrl == null ? "" : System.getenv("TEST_DB_PASSWORD"));
        Flyway.configure().dataSource(source).target("1").load().migrate();
        var jdbc = new JdbcTemplate(source);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM transactions", Long.class)).isZero();
        jdbc.update("INSERT INTO transactions (id, description, amount, type, transaction_date) VALUES "
                + "(101, 'Existing salary', 1234.56, 'INCOME', '2026-10-31'),"
                + "(102, 'Existing expense', 12.34, 'EXPENSE', '2026-11-01')");

        Flyway.configure().dataSource(source).target("3").load().migrate();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM transactions", Long.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT amount FROM transactions WHERE id=101", BigDecimal.class))
                .isEqualByComparingTo("1234.56");
        assertThat(jdbc.queryForObject("SELECT description FROM transactions WHERE id=102", String.class))
                .isEqualTo("Existing expense");
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM categories", Long.class)).isEqualTo(13);
        assertThat(jdbc.queryForList("SELECT name FROM categories WHERE type='INCOME'", String.class))
                .containsExactlyInAnyOrder("Salary", "Freelance", "Allowance", "Gifts", "Other Income");
        assertThat(jdbc.queryForList("SELECT name FROM categories WHERE type='EXPENSE'", String.class))
                .containsExactlyInAnyOrder("Food & Drinks", "Transportation", "Shopping", "Entertainment",
                        "Bills & Utilities", "Education", "Healthcare", "Other");
        assertThat(jdbc.queryForObject("SELECT c.name FROM transactions t JOIN categories c ON t.category_id=c.id WHERE t.id=101",
                String.class)).isEqualTo("Other Income");
        assertThat(jdbc.queryForObject("SELECT c.name FROM transactions t JOIN categories c ON t.category_id=c.id WHERE t.id=102",
                String.class)).isEqualTo("Other");
        Long incomeId = jdbc.queryForObject("SELECT category_id FROM transactions WHERE id=101", Long.class);
        Long expenseId = jdbc.queryForObject("SELECT category_id FROM transactions WHERE id=102", Long.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE transactions SET category_id=? WHERE id=102", incomeId))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("DELETE FROM categories WHERE id=?", expenseId))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO budgets (category_id,budget_year,budget_month,limit_amount) VALUES (?,2026,11,100)", incomeId))
                .isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update("INSERT INTO budgets (category_id,budget_year,budget_month,limit_amount) VALUES (?,2026,11,100)", expenseId);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO budgets (category_id,budget_year,budget_month,limit_amount) VALUES (?,2026,11,100)", expenseId))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("INSERT INTO budgets (category_id,budget_year,budget_month,limit_amount) VALUES (?,2026,13,100)", expenseId))
                .isInstanceOf(DataAccessException.class).hasMessageContaining("chk_budget_month");
        assertThatThrownBy(() -> jdbc.update("INSERT INTO categories (name,name_key,type) VALUES ('salary','salary','INCOME')"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(Flyway.configure().dataSource(source).target("3").load().info().pending()).isEmpty();
    }
}
