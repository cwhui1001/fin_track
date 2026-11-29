package com.fintrack.dashboard;

import com.fintrack.budget.dto.BudgetPage;
import com.fintrack.dashboard.dto.CategorySpendingResponse;
import com.fintrack.dashboard.dto.FinancialSummaryResponse;
import com.fintrack.dashboard.dto.MonthlySummaryResponse;
import com.fintrack.transaction.TransactionFilter;
import com.fintrack.transaction.TransactionType;
import com.fintrack.transaction.dto.TransactionPage;
import jakarta.validation.constraints.*;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService service;

    public DashboardController(DashboardService service) { this.service = service; }

    @GetMapping("/comparison")
    public com.fintrack.dashboard.dto.MonthComparisonResponse comparison(
            @RequestParam(required = false) @Min(1000) @Max(9999) Integer year,
            @RequestParam(required = false) @Min(1) @Max(12) Integer month) {
        return service.comparison(year, month);
    }

    @GetMapping("/summary")
    public FinancialSummaryResponse summary(
            @RequestParam(required = false) @Min(1000) @Max(9999) Integer year,
            @RequestParam(required = false) @Min(1) @Max(12) Integer month) {
        return service.summary(year, month);
    }

    @GetMapping("/monthly")
    public List<MonthlySummaryResponse> monthly(
            @RequestParam(required = false) @Min(1000) @Max(9999) Integer year) {
        return service.monthly(year);
    }

    @GetMapping("/spending-by-category")
    public List<CategorySpendingResponse> spendingByCategory(
            @RequestParam(required = false) @Min(1000) @Max(9999) Integer year,
            @RequestParam(required = false) @Min(1) @Max(12) Integer month) {
        return service.spendingByCategory(year, month);
    }

    @GetMapping("/recent-transactions")
    public TransactionPage recent(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "5") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Positive Long categoryId,
            @RequestParam(required = false) TransactionType type,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate) {
        return service.recent(page, size, new TransactionFilter(categoryId, type, fromDate, toDate));
    }

    @GetMapping("/budget-progress")
    public BudgetPage budgetProgress(
            @RequestParam(defaultValue = "0") @Min(0) int page,
            @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
            @RequestParam(required = false) @Min(1000) @Max(9999) Integer year,
            @RequestParam(required = false) @Min(1) @Max(12) Integer month,
            @RequestParam(required = false) @Positive Long categoryId) {
        return service.budgetProgress(page, size, year, month, categoryId);
    }
}
