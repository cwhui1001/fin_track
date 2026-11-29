package com.fintrack.transaction;
import com.fintrack.security.CurrentUser;
import java.io.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@Transactional(readOnly = true, isolation = org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
public class TransactionCsvService {
 private final TransactionRepository repository;
 private final CurrentUser user;
 public TransactionCsvService(TransactionRepository repository, CurrentUser user) { this.repository = repository; this.user = user; }
 /** Synchronous chunked export keeps one read transaction and its consistent database snapshot. */
 public void write(TransactionFilter filter, Writer writer) throws IOException {
  var specification = filter.specification(user.id());
  writer.write("\uFEFFDescription,Category,Amount,Type,Transaction Date\r\n");
  int page = 0;
  org.springframework.data.domain.Page<Transaction> rows;
  do {
   rows = repository.findAll(specification, PageRequest.of(page++, 500, Sort.by("id")));
   for (Transaction t : rows) {
    writer.write(cell(t.getDescription()) + "," + cell(t.getCategory().getName()) + "," +
     t.getAmount().setScale(2).toPlainString() + "," + t.getType().name() + "," + t.getTransactionDate() + "\r\n");
   }
   writer.flush();
  } while (rows.hasNext());
 }
 static String cell(String value) {
  String stripped = value.stripLeading();
  boolean formula = !stripped.isEmpty() && "=+-@".indexOf(stripped.charAt(0)) >= 0;
  boolean control = !value.isEmpty() && (value.charAt(0) == '\t' || value.charAt(0) == '\r' || value.charAt(0) == '\n');
  String safe = formula || control ? "'" + value : value;
  return "\"" + safe.replace("\"", "\"\"") + "\"";
 }
}
