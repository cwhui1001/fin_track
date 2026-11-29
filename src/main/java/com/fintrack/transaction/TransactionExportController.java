package com.fintrack.transaction;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.constraints.*;
import java.io.IOException;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/transactions")
public class TransactionExportController {
 private final TransactionCsvService csv;
 public TransactionExportController(TransactionCsvService csv) { this.csv = csv; }
 @GetMapping("/export")
 public void export(@RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
   @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
   @RequestParam(required = false) @Positive Long categoryId,
   @RequestParam(required = false) TransactionType type,
   @RequestParam(required = false) @Size(max = 255) String search, HttpServletResponse response) throws IOException {
  TransactionFilter filter = new TransactionFilter(categoryId, type, fromDate, toDate, search);
  response.setContentType("text/csv;charset=UTF-8");
  response.setHeader("Content-Disposition", "attachment; filename=\"fintrack-transactions.csv\"");
  response.setHeader("Cache-Control", "no-store");
  csv.write(filter, response.getWriter());
 }
}
