package com.fintrack.dashboard;
import com.fintrack.FinanceApiTestSupport;
import com.fintrack.category.Category;
import com.fintrack.transaction.TransactionType;
import org.junit.jupiter.api.Test;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class AnalyticsComparisonTest extends FinanceApiTestSupport {
 @Test void comparesAcrossYearBoundaryAndExcludesForeignData() throws Exception {
  persist(TransactionType.INCOME,"1000","2026-12-31");persist(TransactionType.EXPENSE,"200","2026-12-31");
  persist(TransactionType.INCOME,"1500","2027-01-01");persist(TransactionType.EXPENSE,"450","2027-01-31");
  var other=createUser("Other","analytics-other@example.test");
  var foreign=categoryRepository.save(new Category("Foreign",TransactionType.EXPENSE,other));persist(TransactionType.EXPENSE,"9999","2027-01-01",foreign);
  mvc.perform(get("/api/dashboard/comparison?year=2027&month=1")).andExpect(status().isOk())
   .andExpect(jsonPath("$.previousYear").value(2026)).andExpect(jsonPath("$.previousMonth").value(12))
   .andExpect(jsonPath("$.incomeChange").value(500)).andExpect(jsonPath("$.expensesChange").value(250)).andExpect(jsonPath("$.savingsChange").value(250));
 }
 @Test void emptyMinimumDateBoundaryAndInvalidPeriodsAreHandled() throws Exception {
  mvc.perform(get("/api/dashboard/comparison?year=1000&month=1")).andExpect(status().isOk()).andExpect(jsonPath("$.savingsChange").value(0));
  mvc.perform(get("/api/dashboard/comparison?year=2026&month=13")).andExpect(status().isBadRequest());
  anonymousMvc.perform(get("/api/dashboard/comparison")).andExpect(status().isUnauthorized());
 }
}
