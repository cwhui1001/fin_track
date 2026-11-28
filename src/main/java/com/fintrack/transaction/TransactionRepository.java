package com.fintrack.transaction;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface TransactionRepository extends JpaRepository<Transaction, Long>, JpaSpecificationExecutor<Transaction> {
    Optional<Transaction> findByIdAndOwnerId(Long id, Long ownerId);

    @Override
    @EntityGraph(attributePaths = "category")
    Page<Transaction> findAll(Specification<Transaction> specification, Pageable pageable);

    @Query("""
            select coalesce(sum(t.amount), 0) from Transaction t
            where t.owner.id = :ownerId and t.type = :type
              and (:categoryId is null or t.category.id = :categoryId)
              and (:fromDate is null or t.transactionDate >= :fromDate)
              and (:toDate is null or t.transactionDate <= :toDate)
            """)
    BigDecimal sumAmount(@Param("ownerId") Long ownerId, @Param("type") TransactionType type, @Param("categoryId") Long categoryId,
                         @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

    @Query("""
            select month(t.transactionDate) as monthNumber, t.type as type, sum(t.amount) as total
            from Transaction t where t.owner.id = :ownerId and t.transactionDate between :fromDate and :toDate
            group by month(t.transactionDate), t.type
            """)
    List<MonthlyAmount> monthlyAmounts(@Param("ownerId") Long ownerId, @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

    @Query("""
            select t.category.id as categoryId, t.category.name as categoryName, sum(t.amount) as total
            from Transaction t
            where t.owner.id = :ownerId and t.type = com.fintrack.transaction.TransactionType.EXPENSE
              and t.transactionDate between :fromDate and :toDate
            group by t.category.id, t.category.name
            order by sum(t.amount) desc, t.category.id asc
            """)
    List<CategoryAmount> spendingByCategory(@Param("ownerId") Long ownerId, @Param("fromDate") LocalDate fromDate, @Param("toDate") LocalDate toDate);

    interface MonthlyAmount {
        Integer getMonthNumber();
        TransactionType getType();
        BigDecimal getTotal();
    }

    interface CategoryAmount {
        Long getCategoryId();
        String getCategoryName();
        BigDecimal getTotal();
    }
}
