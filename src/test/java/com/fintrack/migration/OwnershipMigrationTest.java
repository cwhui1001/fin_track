package com.fintrack.migration;

import java.math.BigDecimal;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import static org.assertj.core.api.Assertions.*;

class OwnershipMigrationTest {
    @Test
    void preservesAndQuarantinesV3DataAndEnforcesOwnerRelationships() {
        String mysqlUrl = System.getenv("OWNERSHIP_MIGRATION_TEST_DB_URL");
        String url = mysqlUrl == null ? "jdbc:h2:mem:ownership_" + UUID.randomUUID()
                + ";MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE" : mysqlUrl;
        if (mysqlUrl != null && !url.matches("jdbc:mysql://[^/]+/[a-zA-Z0-9_]*_test[a-zA-Z0-9_]*(?:\\?.*)?")) {
            throw new IllegalStateException("Ownership migration requires a dedicated empty MySQL _test database");
        }
        var source = new DriverManagerDataSource(url, mysqlUrl == null ? "sa" : System.getenv("TEST_DB_USERNAME"),
                mysqlUrl == null ? "" : System.getenv("TEST_DB_PASSWORD"));
        Flyway.configure().dataSource(source).target("3").load().migrate();
        var jdbc = new JdbcTemplate(source);
        Long expense = jdbc.queryForObject("SELECT id FROM categories WHERE name_key='other' AND type='EXPENSE'", Long.class);
        jdbc.update("INSERT INTO transactions (id,description,amount,type,transaction_date,category_id) VALUES (101,'Legacy',123.45,'EXPENSE','2026-11-07',?)", expense);
        jdbc.update("INSERT INTO budgets (id,category_id,budget_year,budget_month,limit_amount) VALUES (201,?,2026,11,500)", expense);

        Flyway.configure().dataSource(source).load().migrate();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM users", Long.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM categories WHERE user_id IS NULL", Long.class)).isEqualTo(13);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM transactions WHERE id=101 AND user_id IS NULL", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT COUNT(*) FROM budgets WHERE id=201 AND user_id IS NULL", Long.class)).isEqualTo(1);
        assertThat(jdbc.queryForObject("SELECT amount FROM transactions WHERE id=101", BigDecimal.class)).isEqualByComparingTo("123.45");
        assertThat(jdbc.queryForObject("SELECT limit_amount FROM budgets WHERE id=201", BigDecimal.class)).isEqualByComparingTo("500");

        String hash = new org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder(4).encode(UUID.randomUUID().toString());
        jdbc.update("INSERT INTO users (id,name,email,password_hash,created_at,updated_at) VALUES "
                + "(1001,'A','a@example.test',?,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP),"
                + "(1002,'B','b@example.test',?,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)", hash, hash);
        jdbc.update("UPDATE categories SET user_id=1001 WHERE id=?", expense);
        assertThatThrownBy(() -> jdbc.update("UPDATE transactions SET user_id=1002 WHERE id=101"))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThatThrownBy(() -> jdbc.update("UPDATE budgets SET user_id=1002 WHERE id=201"))
                .isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update("UPDATE transactions SET user_id=1001 WHERE id=101");
        jdbc.update("UPDATE budgets SET user_id=1001 WHERE id=201");
        assertThatThrownBy(() -> jdbc.update("INSERT INTO categories (name,name_key,type,user_id) VALUES ('Other','other','EXPENSE',1001)"))
                .isInstanceOf(DataIntegrityViolationException.class);
        jdbc.update("INSERT INTO categories (name,name_key,type,user_id) VALUES ('Other','other','EXPENSE',1002)");
        assertThatThrownBy(() -> jdbc.update("INSERT INTO users (name,email,password_hash,created_at,updated_at) VALUES ('Duplicate','a@example.test',?,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)", hash))
                .isInstanceOf(DataIntegrityViolationException.class);
        assertThat(Flyway.configure().dataSource(source).load().info().pending()).isEmpty();
    }
}
