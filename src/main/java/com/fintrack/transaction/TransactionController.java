package com.fintrack.transaction;

import com.fintrack.transaction.dto.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.net.URI;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;

@RestController
@RequestMapping("/api/transactions")
public class TransactionController {
    private final TransactionService service;

    public TransactionController(TransactionService service) { this.service = service; }

    @PostMapping
    public ResponseEntity<TransactionResponse> create(@Valid @RequestBody TransactionRequest request) {
        TransactionResponse response = service.create(request);
        return ResponseEntity.created(URI.create("/api/transactions/" + response.id())).body(response);
    }

    @GetMapping
    public TransactionPage list(@RequestParam(defaultValue = "0") @Min(0) int page,
                                @RequestParam(defaultValue = "20") @Min(1) @Max(100) int size,
                                @RequestParam(required = false) @Positive Long categoryId,
                                @RequestParam(required = false) TransactionType type,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
                                @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
                                @RequestParam(required = false) @Size(max = 255) String search,
                                @RequestParam(defaultValue = "id") String sortBy,
                                @RequestParam(defaultValue = "DESC") Sort.Direction direction) {
        return service.list(page, size, new TransactionFilter(categoryId, type, fromDate, toDate, search), sortBy, direction);
    }

    @GetMapping("/{id}")
    public TransactionResponse get(@PathVariable @Positive Long id) { return service.get(id); }

    @PutMapping("/{id}")
    public TransactionResponse update(@PathVariable @Positive Long id,
                                      @Valid @RequestBody TransactionRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable @Positive Long id) {
        service.delete(id);
        return ResponseEntity.noContent().build();
    }
}
