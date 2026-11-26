package com.fintrack.category;

import com.fintrack.transaction.TransactionType;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    boolean existsByNameKeyAndTypeAndIdNot(String nameKey, TransactionType type, Long id);

    List<Category> findByTypeOrderByNameAscIdAsc(TransactionType type);

    @Query(value = """
            SELECT (SELECT COUNT(*) FROM transactions WHERE category_id = :id)
                 + (SELECT COUNT(*) FROM budgets WHERE category_id = :id)
            """, nativeQuery = true)
    long countUsages(@Param("id") Long id);
}
