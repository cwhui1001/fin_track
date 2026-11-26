package com.fintrack.budget;

import com.fintrack.budget.dto.BudgetPage;
import com.fintrack.budget.dto.BudgetRequest;
import com.fintrack.budget.dto.BudgetResponse;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/budgets")
public class BudgetController {
    private final BudgetService service;

    public BudgetController(BudgetService service) { this.service = service; }

    @GetMapping
    public BudgetPage list(@RequestParam(defaultValue = "0") @Min(0) int page,
                           @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                           @RequestParam(required = false) @Min(1000) @Max(9999) Integer year,
                           @RequestParam(required = false) @Min(1) @Max(12) Integer month,
                           @RequestParam(required = false) @Positive Long categoryId) {
        return service.list(page, size, year, month, categoryId);
    }

    @GetMapping("/{id}")
    public BudgetResponse get(@PathVariable @Positive Long id) { return service.get(id); }

    @PostMapping
    public ResponseEntity<BudgetResponse> create(@Valid @RequestBody BudgetRequest request) {
        BudgetResponse response = service.create(request);
        return ResponseEntity.created(URI.create("/api/budgets/" + response.id())).body(response);
    }

    @PutMapping("/{id}")
    public BudgetResponse update(@PathVariable @Positive Long id, @Valid @RequestBody BudgetRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @Positive Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
