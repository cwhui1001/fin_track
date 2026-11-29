package com.fintrack.savings;
import java.util.Optional;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import org.springframework.data.domain.*;
public interface SavingsGoalRepository extends JpaRepository<SavingsGoal, Long> {
 Optional<SavingsGoal> findByIdAndOwnerId(Long id, Long ownerId);
 Page<SavingsGoal> findByOwnerId(Long ownerId, Pageable pageable);
 @Lock(LockModeType.PESSIMISTIC_WRITE)
 @Query("select g from SavingsGoal g where g.id = :id and g.owner.id = :ownerId")
 Optional<SavingsGoal> lockOwned(@Param("id") Long id, @Param("ownerId") Long ownerId);
}
