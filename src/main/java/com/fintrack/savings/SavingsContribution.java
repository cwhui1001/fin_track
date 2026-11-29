package com.fintrack.savings;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.Instant;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
@Entity
@Table(name = "savings_contributions")
public class SavingsContribution {
 @Id @GeneratedValue(strategy = GenerationType.IDENTITY) private Long id;
 @ManyToOne(fetch = FetchType.LAZY, optional = false)
 @JoinColumn(name = "goal_id", nullable = false, updatable = false) private SavingsGoal goal;
 @Enumerated(EnumType.STRING) @Column(nullable = false, length = 12) private ContributionKind kind;
 @Column(nullable = false, precision = 19, scale = 2) private BigDecimal amount;
 @Column(name = "balance_after", nullable = false, precision = 19, scale = 2) private BigDecimal balanceAfter;
 @Column(nullable = false, length = 255) private String note;
 @JdbcTypeCode(SqlTypes.TIMESTAMP) @Column(name = "created_at", nullable = false, updatable = false) private Instant createdAt;
 protected SavingsContribution() {}
 public SavingsContribution(SavingsGoal goal, ContributionKind kind, BigDecimal amount, BigDecimal balanceAfter, String note) {
  this.goal = goal; this.kind = kind; this.amount = amount; this.balanceAfter = balanceAfter;
  this.note = note == null ? "" : note.trim(); this.createdAt = Instant.now();
 }
 public Long getId() { return id; }
 public ContributionKind getKind() { return kind; }
 public BigDecimal getAmount() { return amount; }
 public BigDecimal getBalanceAfter() { return balanceAfter; }
 public String getNote() { return note; }
 public Instant getCreatedAt() { return createdAt; }
}
