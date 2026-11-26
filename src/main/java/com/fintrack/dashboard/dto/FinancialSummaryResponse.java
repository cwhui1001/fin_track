package com.fintrack.dashboard.dto;

import java.math.BigDecimal;

public record FinancialSummaryResponse(BigDecimal totalIncome, BigDecimal totalExpenses, BigDecimal netBalance,
                                       int year, int month, BigDecimal monthlyIncome, BigDecimal monthlyExpenses,
                                       BigDecimal monthlySavings, BigDecimal savingsRate) { }
