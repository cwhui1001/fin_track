package com.fintrack.savings;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.*;
public interface SavingsContributionRepository extends JpaRepository<SavingsContribution, Long> {
 Page<SavingsContribution> findByGoalId(Long goalId, Pageable pageable);
}
