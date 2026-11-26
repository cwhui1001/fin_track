# FinTrack learning guide

## Milestone 1: backend foundation

### Files and responsibilities

| File or directory | Purpose |
| --- | --- |
| `pom.xml` | Maven dependencies, Spring Boot parent, Java 21 compiler target, executable JAR plugin |
| `mvnw`, `mvnw.cmd`, `.mvn/wrapper/` | Reproducible Maven 3.9.11 bootstrap |
| `compose.yaml`, `.env.example` | Local MySQL service and credential variable examples |
| `src/main/resources/application.yml` | Local bind address, environment-based database settings, JPA and Flyway configuration |
| `db/migration/V1__create_transactions.sql` | First versioned table migration and database constraints |
| `FinTrackApplication.java` | Application entry point and component discovery |
| `transaction/Transaction.java`, `TransactionType.java` | Persistent transaction and allowed income/expense values |
| `transaction/TransactionRepository.java` | Database access supplied by Spring Data |
| `transaction/TransactionService.java` | Transaction boundaries, CRUD rules, DTO mapping |
| `transaction/TransactionController.java` | REST routes, input validation, HTTP status codes |
| `transaction/dto/` | Request, response, and stable paginated response records |
| `exception/` | Missing-record exception and centralized HTTP error handling |
| `src/test/java/` | Mockito service tests and full-context API/persistence tests |
| `src/test/resources/application-test.yml` | Isolated test database with optional dedicated MySQL overrides |
| `README.md` | Setup, endpoint contract, verification, and troubleshooting |

Java source paths start at `src/main/java/com/fintrack/`; resource paths start at `src/main/resources/`.

### Architecture and request flow

`HTTP JSON → Controller → Service → Repository → MySQL`

Spring MVC converts JSON to `TransactionRequest`. `@Valid` checks its constraints before calling the service. The service creates or loads a JPA entity, asks the repository to persist it, and maps it to a response DTO. Spring converts that DTO to JSON. DTOs keep the database model out of the public HTTP contract.

For PUT, the service loads an existing entity inside a transaction and changes its fields. Hibernate detects those changes and writes them when the transaction commits (dirty checking). An extra `save()` is unnecessary for this managed entity. DELETE loads first so a missing record returns 404. Lists use database pagination with a maximum page size and consistent descending ID order.

Exceptions propagate to `ApiExceptionHandler`. `ResponseEntityExceptionHandler` handles standard MVC errors such as invalid parameters, unsupported methods, and unsupported content types. The custom advice adds missing-record handling, field validation details, safe malformed-body messages, and a generic internal error response.

At startup Flyway executes each pending migration and records it in `flyway_schema_history`. Hibernate then checks the entity mapping against the schema using `ddl-auto: validate`. Applied migrations are immutable; schema changes require a new numbered SQL migration.

### Major Java concepts

- **Classes and encapsulation:** `Transaction` keeps fields private and exposes getters plus one update method. Its protected no-argument constructor lets JPA instantiate entities.
- **Interfaces:** `TransactionRepository` declares a contract; Spring creates its implementation at runtime. `JpaRepository<Transaction, Long>` uses generics to specify entity and ID types.
- **Records:** request and response records are concise data carriers with generated constructors and accessors such as `amount()`. They suit DTOs; JPA entities need a different lifecycle.
- **Enums:** `TransactionType` restricts values to `INCOME` or `EXPENSE`. `EnumType.STRING` stores names so reordering enum constants does not change database meaning.
- **BigDecimal:** stores base-10 amounts without binary floating-point errors. Construct values from decimal strings in Java. `DECIMAL(19,2)` and `@Digits` align persistence and request limits; excess precision is rejected rather than silently rounded.
- **LocalDate:** represents a calendar date without a time or timezone, suitable for the entered transaction date.
- **Exceptions and Optional:** repository lookups return `Optional`; `orElseThrow` produces a clear exception when the record is absent.
- **Constructor injection:** Spring supplies the repository to the service and service to the controller. Final fields make dependencies explicit and make isolated tests easy.

### Important annotations and methods

| Annotation/method | Meaning here |
| --- | --- |
| `@SpringBootApplication`, `main` | Configure, discover, and start the application |
| `@Entity`, `@Table`, `@Column` | Map Java fields to table columns |
| `@Id`, `@GeneratedValue` | Database-generated primary key |
| `@Service` | Register application logic as a Spring bean |
| `@Transactional(readOnly = true)` | Default read transaction boundary; write methods override with `@Transactional` |
| `@RestController`, mapping annotations | Route requests and serialize responses |
| `@RequestBody`, `@PathVariable`, `@RequestParam` | Read JSON, IDs, and pagination input |
| `@Valid`, `@NotNull`, `@NotBlank`, `@Digits`, `@DecimalMin`, `@Size` | Validate request fields |
| `@Min`, `@Max`, `@Positive` | Validate pagination and path IDs through MVC method validation |
| `ResponseEntity.created`, `noContent` | Return 201 with Location or 204 without a body |
| `@RestControllerAdvice`, `@ExceptionHandler` | Centralize error responses |
| `@SpringBootTest`, `@AutoConfigureMockMvc` | Exercise real application layers through mock HTTP requests |
| `@ExtendWith(MockitoExtension.class)` | Run isolated service tests with mock repository dependencies |

### Running, testing, and debugging

Follow the README to set `JAVA_HOME`, start MySQL, set `DB_USERNAME`/`DB_PASSWORD`, and run `./mvnw.cmd spring-boot:run`. The API is local-only at `127.0.0.1:8080`. No authentication exists yet; do not deploy or publicly expose it before Milestone 3 implements authentication and record ownership checks.

Run `./mvnw.cmd clean verify`. Default tests use H2 and execute the Flyway SQL; optionally use the documented `TEST_DB_*` variables with a dedicated MySQL test database. Service tests isolate mapping and missing-record behavior; API tests verify validation, persistence, pagination, status codes, and the configured local boundary. Reports appear under `target/surefire-reports`.

For startup failures, inspect the first underlying cause: missing environment variable, wrong Java version, unavailable MySQL, or migration failure. For 400 responses, read `errors` and check the payload against the request record. For 404, check that the transaction exists. Unexpected failures deliberately hide database details and log only the exception class to avoid leaking financial data; use a local debugger for deeper investigation. Never commit `.env` or log request bodies.

### Milestone verification

Executed the Maven wrapper's `clean verify` lifecycle on Java 21: **28 tests passed**, with no failures, errors, or skipped tests. The executable JAR was built successfully. The tests ran the Flyway migration and Hibernate schema validation against H2. A live MySQL run was unavailable because the local Docker engine was not running; use the README's dedicated MySQL test database procedure to verify that environment.

The development machine's default `JAVA_HOME` points to Java 17. A Java 21 SDK was downloaded into the ignored `.tools/` directory for verification. Set `JAVA_HOME` to an installed JDK 21 before using the normal README commands; the project targets Java 21 regardless of the machine default.
