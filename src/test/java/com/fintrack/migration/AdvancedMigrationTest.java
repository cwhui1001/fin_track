package com.fintrack.migration;
import java.util.UUID;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import static org.assertj.core.api.Assertions.*;
class AdvancedMigrationTest {
 @Test void upgradesV4WithoutChangingFinanceAndPreservesAllocationConstraints() {
  String mysql=System.getenv("ADVANCED_MIGRATION_TEST_DB_URL");
  String url=mysql==null?"jdbc:h2:mem:advanced_"+UUID.randomUUID()+";MODE=MySQL;DB_CLOSE_DELAY=-1;DATABASE_TO_LOWER=TRUE":mysql;
  if(mysql!=null&&!url.matches("jdbc:mysql://[^/]+/[a-zA-Z0-9_]*_test[a-zA-Z0-9_]*(?:\\?.*)?"))throw new IllegalStateException("Requires a dedicated empty MySQL _test database");
  var source=new DriverManagerDataSource(url,mysql==null?"sa":System.getenv("TEST_DB_USERNAME"),mysql==null?"":System.getenv("TEST_DB_PASSWORD"));
  Flyway.configure().dataSource(source).target("4").load().migrate();
  var sql=new JdbcTemplate(source);
  sql.update("INSERT INTO users(id,name,email,password_hash,created_at,updated_at) VALUES(8001,'Existing','existing@example.test','test-only-hash',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
  Long category=sql.queryForObject("SELECT id FROM categories WHERE name_key='other' AND type='EXPENSE'",Long.class);
  sql.update("INSERT INTO transactions(description,amount,type,transaction_date,category_id) VALUES('Preserved',123.45,'EXPENSE','2026-11-01',?)",category);
  Flyway.configure().dataSource(source).load().migrate();
  assertThat(sql.queryForObject("SELECT amount FROM transactions WHERE description='Preserved'",java.math.BigDecimal.class)).isEqualByComparingTo("123.45");
  assertThat(sql.queryForObject("SELECT theme FROM users WHERE id=8001",String.class)).isEqualTo("SYSTEM");
  assertThat(sql.queryForObject("SELECT password_version FROM users WHERE id=8001",Long.class)).isZero();
  sql.update("INSERT INTO savings_goals(id,user_id,name,target_amount,target_date,description) VALUES(9001,8001,'Goal',100,'2028-02-29','')");
  assertThatThrownBy(()->sql.update("INSERT INTO savings_contributions(goal_id,kind,amount,balance_after,note,created_at) VALUES(9001,'WITHDRAWAL',1,-1,'',CURRENT_TIMESTAMP)")).isInstanceOf(org.springframework.dao.DataAccessException.class).satisfies(e->assertThat(e.getMessage()).containsIgnoringCase("ck_contribution_balance"));
 }
}
