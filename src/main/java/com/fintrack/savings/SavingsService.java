package com.fintrack.savings;
import com.fintrack.savings.dto.*;
import com.fintrack.security.CurrentUser;
import com.fintrack.exception.*;
import java.math.BigDecimal;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
@Transactional(readOnly = true)
public class SavingsService {
 private static final BigDecimal MAX = new BigDecimal("99999999999999999.99");
 private final SavingsGoalRepository goals;
 private final SavingsContributionRepository contributions;
 private final CurrentUser user;
 public SavingsService(SavingsGoalRepository goals, SavingsContributionRepository contributions, CurrentUser user) {
  this.goals = goals; this.contributions = contributions; this.user = user;
 }
 public SavingsPage<GoalResponse> list(int page, int size) {
  return SavingsPage.from(goals.findByOwnerId(user.id(), PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))).map(GoalResponse::from));
 }
 public GoalResponse get(Long id) { return GoalResponse.from(find(id, false)); }
 @Transactional public GoalResponse create(GoalRequest r) {
  return GoalResponse.from(goals.saveAndFlush(new SavingsGoal(user.entity(), r.name(), r.targetAmount(), r.targetDate(), r.description())));
 }
 @Transactional public GoalResponse update(Long id, GoalRequest r) {
  SavingsGoal g = find(id, true); g.update(r.name(), r.targetAmount(), r.targetDate(), r.description());
  goals.flush(); return GoalResponse.from(g);
 }
 @Transactional public void delete(Long id) { goals.delete(find(id, true)); }
 @Transactional public GoalResponse allocate(Long id, ContributionRequest r) {
  SavingsGoal g = find(id, true);
  BigDecimal balance = r.kind() == ContributionKind.CONTRIBUTION ? g.getSavedAmount().add(r.amount()) : g.getSavedAmount().subtract(r.amount());
  if (balance.signum() < 0) throw new InvalidRequestException("Withdrawal cannot exceed the amount saved");
  if (balance.compareTo(MAX) > 0) throw new InvalidRequestException("Saved amount exceeds the supported maximum");
  g.allocate(balance);
  contributions.save(new SavingsContribution(g, r.kind(), r.amount(), balance, r.note()));
  goals.flush(); return GoalResponse.from(g);
 }
 public SavingsPage<ContributionResponse> history(Long id, int page, int size) {
  find(id, false);
  return SavingsPage.from(contributions.findByGoalId(id, PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "id"))).map(ContributionResponse::from));
 }
 private SavingsGoal find(Long id, boolean lock) {
  return (lock ? goals.lockOwned(id, user.id()) : goals.findByIdAndOwnerId(id, user.id()))
   .orElseThrow(() -> new ResourceNotFoundException("Savings goal", id));
 }
}
