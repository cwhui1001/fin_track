package com.fintrack.transaction;
import com.fintrack.FinanceApiTestSupport;
import com.fintrack.category.Category;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import static org.assertj.core.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
class TransactionExportTest extends FinanceApiTestSupport {
 @Test void exportsOnlyOwnedFilteredRecordsWithExactMoneyAndSafeUtf8Cells() throws Exception {
  var category=categoryRepository.save(new Category("Dining, \"Cafe\" "+Character.toString(0x5496),TransactionType.EXPENSE,user));
  repository.save(new Transaction("=HYPERLINK(\"bad\")",new BigDecimal("99999999999999999.99"),TransactionType.EXPENSE,LocalDate.of(2026,12,31),category));
  persist(TransactionType.EXPENSE,"2","2027-01-01");
  var other=createUser("Other","csv-other@example.test");
  var foreign=categoryRepository.save(new Category("Private",TransactionType.EXPENSE,other));
  persist(TransactionType.EXPENSE,"999","2026-12-31",foreign);
  String body=mvc.perform(get("/api/transactions/export?fromDate=2026-12-31&toDate=2026-12-31"))
   .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith("text/csv"))
   .andExpect(header().string("Content-Disposition","attachment; filename=\"fintrack-transactions.csv\"")).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
  assertThat(body).startsWith("\uFEFFDescription,Category,Amount,Type,Transaction Date\r\n");
  assertThat(body).contains("\"'=HYPERLINK(\"\"bad\"\")\"").contains("99999999999999999.99").contains("\"\"Cafe\"\"").doesNotContain("Private","2027-01-01");
 }
 @Test void exportsAcrossChunkBoundaryWithoutDroppingRows() throws Exception {
  var rows=new java.util.ArrayList<Transaction>();
  for(int i=0;i<501;i++)rows.add(new Transaction("Row "+i,new BigDecimal("0.01"),TransactionType.EXPENSE,LocalDate.of(2026,1,1),expenseCategory));
  repository.saveAllAndFlush(rows);
  String body=mvc.perform(get("/api/transactions/export")).andExpect(status().isOk()).andReturn().getResponse().getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
  assertThat(body.lines().count()).isEqualTo(502);
  assertThat(body).contains("\"Row 0\"").contains("\"Row 500\"");
 }
 @Test void safelyEscapesFormulaPrefixesAndNewlines() {
  for(String text:new String[]{"=1","+1","-1","@SUM(1)","  =1","\ttext","\rtext","\ntext"}) assertThat(TransactionCsvService.cell(text)).startsWith("\"'");
  assertThat(TransactionCsvService.cell("Hello, \"world\"\nnext")).isEqualTo("\"Hello, \"\"world\"\"\nnext\"");
 }
 @Test void exportRequiresAuthAndOrderedDatesAndSupportsEmptyResults() throws Exception {
  anonymousMvc.perform(get("/api/transactions/export")).andExpect(status().isUnauthorized());
  mvc.perform(get("/api/transactions/export?fromDate=2026-12-31&toDate=2026-01-01")).andExpect(status().isBadRequest());
  var response=mvc.perform(get("/api/transactions/export")).andExpect(status().isOk()).andReturn().getResponse();
  assertThat(response.getContentAsString(java.nio.charset.StandardCharsets.UTF_8)).hasLineCount(1);
 }
}
