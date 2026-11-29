package com.fintrack.dashboard;

import com.fintrack.security.CurrentUser;
import com.fintrack.budget.BudgetService;
import com.fintrack.budget.dto.BudgetPage;
import com.fintrack.dashboard.dto.CategorySpendingResponse;
import com.fintrack.dashboard.dto.FinancialSummaryResponse;
import com.fintrack.dashboard.dto.MonthlySummaryResponse;
import com.fintrack.transaction.TransactionFilter;
import com.fintrack.transaction.TransactionRepository;
import com.fintrack.transaction.TransactionService;
import com.fintrack.transaction.TransactionType;
import com.fintrack.transaction.dto.TransactionPage;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Year;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class DashboardService {
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal ZERO = new BigDecimal("0.00");

    private final TransactionRepository repository;
    private final TransactionService transactionService;
    private final BudgetService budgetService;
    private final CurrentUser currentUser;

    public DashboardService(TransactionRepository repository, TransactionService transactionService,
                            BudgetService budgetService, CurrentUser currentUser) {
        this.repository = repository;
        this.transactionService = transactionService;
        this.budgetService = budgetService;
        this.currentUser = currentUser;
    }

    public FinancialSummaryResponse summary(Integer year, Integer month) {
        YearMonth period = period(year, month);
        BigDecimal totalIncome = sum(TransactionType.INCOME, null, null);
        BigDecimal totalExpenses = sum(TransactionType.EXPENSE, null, null);
        BigDecimal income = sum(TransactionType.INCOME, period.atDay(1), period.atEndOfMonth());
        BigDecimal expenses = sum(TransactionType.EXPENSE, period.atDay(1), period.atEndOfMonth());
        return new FinancialSummaryResponse(totalIncome, totalExpenses, totalIncome.subtract(totalExpenses),
                period.getYear(), period.getMonthValue(), income, expenses, income.subtract(expenses),
                savingsRate(income, expenses));
    }

    public com.fintrack.dashboard.dto.MonthComparisonResponse comparison(Integer year, Integer month) {
        YearMonth period = period(year, month);
        YearMonth previous = period.minusMonths(1);
        BigDecimal income = sum(TransactionType.INCOME, period.atDay(1), period.atEndOfMonth());
        BigDecimal expenses = sum(TransactionType.EXPENSE, period.atDay(1), period.atEndOfMonth());
        BigDecimal oldIncome = previous.getYear() < 1000 ? ZERO : sum(TransactionType.INCOME, previous.atDay(1), previous.atEndOfMonth());
        BigDecimal oldExpenses = previous.getYear() < 1000 ? ZERO : sum(TransactionType.EXPENSE, previous.atDay(1), previous.atEndOfMonth());
        BigDecimal savings = income.subtract(expenses);
        BigDecimal oldSavings = oldIncome.subtract(oldExpenses);
        return new com.fintrack.dashboard.dto.MonthComparisonResponse(period.getYear(), period.getMonthValue(), previous.getYear(),
                previous.getMonthValue(), income, expenses, savings, oldIncome, oldExpenses, oldSavings,
                income.subtract(oldIncome), expenses.subtract(oldExpenses), savings.subtract(oldSavings));
    }

    public List<MonthlySummaryResponse> monthly(Integer requestedYear) {
        int year = requestedYear == null ? Year.now().getValue() : requestedYear;
        var totals = repository.monthlyAmounts(currentUser.id(), LocalDate.of(year, 1, 1), LocalDate.of(year, 12, 31));
        Map<Integer, BigDecimal> incomes = new HashMap<>();
        Map<Integer, BigDecimal> expenses = new HashMap<>();
        for (var total : totals) {
            (total.getType() == TransactionType.INCOME ? incomes : expenses)
                    .put(total.getMonthNumber(), total.getTotal().setScale(2, RoundingMode.HALF_UP));
        }
        var result = new ArrayList<MonthlySummaryResponse>();
        for (int month = 1; month <= 12; month++) {
            BigDecimal income = incomes.getOrDefault(month, ZERO);
            BigDecimal expense = expenses.getOrDefault(month, ZERO);
            result.add(new MonthlySummaryResponse(year, month, income, expense,
                    income.subtract(expense), savingsRate(income, expense)));
        }
        return result;
    }

    public List<CategorySpendingResponse> spendingByCategory(Integer year, Integer month) {
        YearMonth period = period(year, month);
        var amounts = repository.spendingByCategory(currentUser.id(), period.atDay(1), period.atEndOfMonth());
        BigDecimal total = amounts.stream().map(TransactionRepository.CategoryAmount::getTotal)
                .reduce(ZERO, BigDecimal::add);
        return amounts.stream().map(amount -> new CategorySpendingResponse(
                amount.getCategoryId(), amount.getCategoryName(),
                amount.getTotal().setScale(2, RoundingMode.HALF_UP),
                amount.getTotal().multiply(HUNDRED).divide(total, 2, RoundingMode.HALF_UP))).toList();
    }

    public TransactionPage recent(int page, int size, TransactionFilter filter) {
        return transactionService.recent(page, size, filter);
    }

    public BudgetPage budgetProgress(int page, int size, Integer year, Integer month, Long categoryId) {
        YearMonth period = period(year, month);
        return budgetService.list(page, size, period.getYear(), period.getMonthValue(), categoryId);
    }

    private BigDecimal sum(TransactionType type, LocalDate fromDate, LocalDate toDate) {
        return repository.sumAmount(currentUser.id(), type, null, fromDate, toDate).setScale(2, RoundingMode.HALF_UP);
    }

    private BigDecimal savingsRate(BigDecimal income, BigDecimal expenses) {
        if (income.signum() <= 0) return null;
        return income.subtract(expenses).multiply(HUNDRED).divide(income, 2, RoundingMode.HALF_UP);
    }

    private YearMonth period(Integer year, Integer month) {
        YearMonth now = YearMonth.now();
        return YearMonth.of(year == null ? now.getYear() : year, month == null ? now.getMonthValue() : month);
    }
}
