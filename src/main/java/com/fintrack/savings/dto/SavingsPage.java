package com.fintrack.savings.dto;
import java.util.List;
import org.springframework.data.domain.Page;
public record SavingsPage<T>(List<T> content, int page, int size, long totalElements, int totalPages) {
 public static <T> SavingsPage<T> from(Page<T> p) { return new SavingsPage<>(p.getContent(), p.getNumber(), p.getSize(), p.getTotalElements(), p.getTotalPages()); }
}
