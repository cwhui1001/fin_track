package com.fintrack.savings;
import com.fintrack.user.User;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
@Entity
@Table(name = "savings_goals")
public class SavingsGoal {
 @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch = FetchType.LAZY, optional = false)
 @JoinColumn(name = "user_id", nullable = false, updatable = false) private User owner;
 @Column(nullable = false, length = 100) private String name;
 @Column(name = "target_amount", nullable = false, precision = 19, scale = 2) private BigDecimal targetAmount;
 @Column(name = "saved_amount", nullable = false, precision = 19, scale = 2) private BigDecimal savedAmount = new BigDecimal("0.00");
 @Column(name = "target_date", nullable = false) private LocalDate targetDate;
 @Column(nullable = false, length = 1000) private String description;
 protected SavingsGoal() {}
 public SavingsGoal(User owner, String name, BigDecimal targetAmount, LocalDate targetDate, String description) {
  this.owner = owner; update(name, targetAmount, targetDate, description);
 }
 public void update(String name, BigDecimal targetAmount, LocalDate targetDate, String description) {
  this.name = name.trim(); this.targetAmount = targetAmount; this.targetDate = targetDate; this.description = description == null ? "" : description.trim();
 }
 public void allocate(BigDecimal balance) { savedAmount = balance; }
 public Long getId() { return id; }
 public String getName() { return name; }
 public BigDecimal getTargetAmount() { return targetAmount; }
 public BigDecimal getSavedAmount() { return savedAmount; }
 public LocalDate getTargetDate() { return targetDate; }
 public String getDescription() { return description; }
}
