package com.fintrack.category;

import com.fintrack.transaction.TransactionType;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    Optional<Category> findByIdAndOwnerId(Long id, Long ownerId);
    boolean existsByOwnerIdAndNameKeyAndTypeAndIdNot(Long ownerId, String nameKey, TransactionType type, Long id);
    List<Category> findAllByOwnerId(Long ownerId, Sort sort);
    List<Category> findByOwnerIdAndTypeOrderByNameAscIdAsc(Long ownerId, TransactionType type);

    @Query(value = """
            SELECT (SELECT COUNT(*) FROM transactions WHERE category_id = :id AND user_id = :ownerId)
                 + (SELECT COUNT(*) FROM budgets WHERE category_id = :id AND user_id = :ownerId)
            """, nativeQuery = true)
    long countUsages(@Param("id") Long id, @Param("ownerId") Long ownerId);
}
