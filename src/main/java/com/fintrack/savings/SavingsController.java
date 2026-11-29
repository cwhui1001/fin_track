package com.fintrack.savings;
import com.fintrack.savings.dto.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.net.URI;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/savings-goals")
public class SavingsController {
 private final SavingsService service;
 public SavingsController(SavingsService service) { this.service = service; }
 @GetMapping public SavingsPage<GoalResponse> list(@RequestParam(defaultValue = "0") @Min(0) int page, @RequestParam(defaultValue = "12") @Min(1) @Max(100) int size) { return service.list(page, size); }
 @PostMapping public ResponseEntity<GoalResponse> create(@Valid @RequestBody GoalRequest r) {
  GoalResponse goal = service.create(r); return ResponseEntity.created(URI.create("/api/savings-goals/" + goal.id())).body(goal);
 }
 @GetMapping("/{id}") public GoalResponse get(@PathVariable @Positive Long id) { return service.get(id); }
 @PutMapping("/{id}") public GoalResponse update(@PathVariable @Positive Long id, @Valid @RequestBody GoalRequest r) { return service.update(id, r); }
 @DeleteMapping("/{id}") public ResponseEntity<Void> delete(@PathVariable @Positive Long id) { service.delete(id); return ResponseEntity.noContent().build(); }
 @PostMapping("/{id}/contributions") public GoalResponse allocate(@PathVariable @Positive Long id, @Valid @RequestBody ContributionRequest r) { return service.allocate(id, r); }
 @GetMapping("/{id}/contributions") public SavingsPage<ContributionResponse> history(@PathVariable @Positive Long id, @RequestParam(defaultValue = "0") @Min(0) int page, @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size) { return service.history(id, page, size); }
}
