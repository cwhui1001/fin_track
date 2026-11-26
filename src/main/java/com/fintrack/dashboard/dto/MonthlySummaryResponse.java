package com.fintrack.dashboard.dto;

import java.math.BigDecimal;

public record MonthlySummaryResponse(int year, int month, BigDecimal income, BigDecimal expenses,
                                     BigDecimal savings, BigDecimal savingsRate) { }
