package com.fintrack.transaction;

import com.fintrack.exception.InvalidRequestException;
import jakarta.persistence.criteria.Predicate;
import java.time.LocalDate;
import java.util.ArrayList;
import org.springframework.data.jpa.domain.Specification;

public record TransactionFilter(Long categoryId, TransactionType type, LocalDate fromDate, LocalDate toDate) {
    public TransactionFilter {
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new InvalidRequestException("fromDate must be on or before toDate");
        }
        if ((fromDate != null && (fromDate.getYear() < 1000 || fromDate.getYear() > 9999))
                || (toDate != null && (toDate.getYear() < 1000 || toDate.getYear() > 9999))) {
            throw new InvalidRequestException("Date filters must use years between 1000 and 9999");
        }
    }

    public Specification<Transaction> specification(Long ownerId) {
        return (root, query, builder) -> {
            var predicates = new ArrayList<Predicate>();
            predicates.add(builder.equal(root.get("owner").get("id"), ownerId));
            if (categoryId != null) predicates.add(builder.equal(root.get("category").get("id"), categoryId));
            if (type != null) predicates.add(builder.equal(root.get("type"), type));
            if (fromDate != null) predicates.add(builder.greaterThanOrEqualTo(root.get("transactionDate"), fromDate));
            if (toDate != null) predicates.add(builder.lessThanOrEqualTo(root.get("transactionDate"), toDate));
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}
