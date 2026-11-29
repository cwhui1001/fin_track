package com.fintrack.health;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
@RestController
@RequestMapping("/api/health")
public class HealthController {
 private final DataSource dataSource;
 public HealthController(DataSource dataSource) { this.dataSource = dataSource; }
 @GetMapping("/live") public Map<String, String> live() { return Map.of("status", "UP"); }
 @GetMapping("/ready") public ResponseEntity<Map<String, String>> ready() {
  try (var connection = dataSource.getConnection()) {
   if (connection.isValid(2)) return ResponseEntity.ok(Map.of("status", "UP"));
  } catch (java.sql.SQLException ignored) { /* No infrastructure details in public responses. */ }
  return ResponseEntity.status(503).body(Map.of("status", "DOWN"));
 }
}
