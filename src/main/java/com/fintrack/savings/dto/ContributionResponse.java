package com.fintrack.savings.dto;
import com.fintrack.savings.*;
import java.math.BigDecimal;
import java.time.Instant;
public record ContributionResponse(Long id, ContributionKind kind, BigDecimal amount, BigDecimal balanceAfter, String note, Instant createdAt) {
 public static ContributionResponse from(SavingsContribution c) {
  return new ContributionResponse(c.getId(), c.getKind(), c.getAmount(), c.getBalanceAfter(), c.getNote(), c.getCreatedAt());
 }
}
