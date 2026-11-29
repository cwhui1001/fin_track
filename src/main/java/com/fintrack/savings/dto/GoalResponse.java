package com.fintrack.savings.dto;
import com.fintrack.savings.SavingsGoal;
import java.math.*;
import java.time.LocalDate;
public record GoalResponse(Long id, String name, BigDecimal targetAmount, BigDecimal savedAmount,
 LocalDate targetDate, String description, BigDecimal remainingAmount, BigDecimal progressPercentage, String status) {
 public static GoalResponse from(SavingsGoal g) {
  return new GoalResponse(g.getId(), g.getName(), g.getTargetAmount(), g.getSavedAmount(), g.getTargetDate(), g.getDescription(),
   g.getTargetAmount().subtract(g.getSavedAmount()).max(BigDecimal.ZERO),
   g.getSavedAmount().multiply(new BigDecimal("100")).divide(g.getTargetAmount(), 2, RoundingMode.HALF_UP),
   g.getSavedAmount().compareTo(g.getTargetAmount()) >= 0 ? "COMPLETED" : "ACTIVE");
 }
}
