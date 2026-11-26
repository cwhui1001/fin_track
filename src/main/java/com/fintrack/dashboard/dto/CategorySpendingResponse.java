package com.fintrack.dashboard.dto;

import java.math.BigDecimal;

public record CategorySpendingResponse(Long categoryId, String categoryName, BigDecimal spentAmount,
                                       BigDecimal percentage) { }
