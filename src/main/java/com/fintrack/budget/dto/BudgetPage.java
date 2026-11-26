package com.fintrack.budget.dto;

import java.util.List;

public record BudgetPage(List<BudgetResponse> content, int page, int size, long totalElements, int totalPages) { }
