package com.fintrack.budget;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface BudgetRepository extends JpaRepository<Budget, Long>, JpaSpecificationExecutor<Budget> {
    boolean existsByCategoryIdAndYearAndMonthAndIdNot(Long categoryId, int year, int month, Long id);

    @Override
    @EntityGraph(attributePaths = "category")
    Page<Budget> findAll(Specification<Budget> specification, Pageable pageable);
}
