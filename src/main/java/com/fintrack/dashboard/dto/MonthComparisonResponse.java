package com.fintrack.dashboard.dto;
import java.math.BigDecimal;
public record MonthComparisonResponse(int year, int month, int previousYear, int previousMonth,
 BigDecimal income, BigDecimal expenses, BigDecimal savings, BigDecimal previousIncome, BigDecimal previousExpenses,
 BigDecimal previousSavings, BigDecimal incomeChange, BigDecimal expensesChange, BigDecimal savingsChange) {}
