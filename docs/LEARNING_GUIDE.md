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

`HTTP JSON â†’ Controller â†’ Service â†’ Repository â†’ MySQL`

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

## Milestone 2: finance features

### New files and changed responsibilities

| Files under `src/main/java/com/fintrack/` | Responsibility |
| --- | --- |
| `category/Category.java`, `CategoryRepository.java` | Store names/types and query duplicates, lists, and usage counts |
| `category/CategoryService.java`, `CategoryController.java`, `category/dto/*` | Category CRUD, validation, type checks, and response records |
| `transaction/TransactionFilter.java` | Combine optional category/type/date predicates for paginated queries |
| Existing transaction entity, DTOs, repository, service, controller | Require a matching category; include category DTOs; expose filters and financial aggregate queries |
| `budget/Budget.java`, `BudgetRepository.java` | Store one limit for an expense category and calendar month |
| `budget/BudgetService.java`, `BudgetController.java`, `BudgetStatus.java`, `budget/dto/*` | Budget CRUD, duplicate checks, spending/progress calculations, status, and pagination |
| `dashboard/DashboardService.java`, `DashboardController.java`, `dashboard/dto/*` | Compose actual income/expense sums into summaries, monthly series, category spending, recent transactions, and budget progress |
| `exception/ResourceNotFoundException.java`, `ConflictException.java`, `InvalidRequestException.java` | Shared 404, 409, and 400 business errors handled by the existing advice |

Resource additions: `db/migration/V2__add_categories.sql` and `V3__add_budgets.sql`. V1 is unchanged. Tests add shared `FinanceApiTestSupport`, category/budget/dashboard API suites, transaction category/filter tests, and a migration-preservation test. Existing transaction tests now supply categories; their original precision/CRUD/validation coverage remains.

### Relationships and database rules

Many transactions belong to one category, and many monthly budgets may belong to the same expense category. Each entity maps this with `@ManyToOne(fetch = LAZY)` and `@JoinColumn(name = "category_id")`. There is no cascade delete: deleting a category must never silently delete financial records. Services map entities to DTOs inside their transaction, so lazy category data is available even with Open Session in View disabled. Paginated entity graphs fetch categories with list results.

A foreign key is a database rule requiring the referenced category to exist. The transaction foreign key uses `(category_id, type)`, preventing an income row from using an expense category even through direct SQL. Budgets use a fixed `category_type = EXPENSE` column and the same composite reference. The unique `(id,type)` key on categories supports these foreign keys.

Other constraints protect case-normalized category names within a type and unique category/year/month budgets. Services provide readable errors before writing; database constraints also protect concurrent requests. Conflicts return 409. A used category can be renamed, but its type cannot change until its financial references are removed.

V2 first creates all 13 requested categories, adds a temporarily nullable transaction category, and backfills existing rows using Other Income or Other. Only then does it apply NOT NULL and the foreign key. Amounts, descriptions, IDs, dates, and types are preserved. V3 adds budgets without changing old transactions. Indexes support category/date/type and budget period filters.

### Queries, transactions, and calculations

`JpaSpecificationExecutor` accepts dynamically combined predicates: only supplied category, type, and date filters are included. The existing page wrapper and size limit remain. Transaction lists sort by ID descending; recent transactions sort by financial date descending, then ID to break ties.

JPQL `SUM` runs in the database, so services do not load every transaction to add amounts. `COALESCE` converts an empty sum into zero. Repository projection interfaces fetch only the grouped month/category totals needed by charts.

For each budget, `YearMonth.atDay(1)` and `atEndOfMonth()` define inclusive boundaries. Because transaction dates are `LocalDate`, the last day includes the whole calendar day without time-zone conversion. February and leap years are handled by Java. Only persisted expenses matching that category and month count.

`BigDecimal` handles amounts, subtraction, division, and percentages. Monetary inputs reject excess decimal places. Percentage division explicitly uses scale 2 and `RoundingMode.HALF_UP`. Remaining budget is allowed to be negative. Status compares original amounts with `limit * 0.80` and the full limit before rounding: 79.9999% displayed as 80.00% still has NORMAL status. Exactly 100% is WARNING; strictly more is EXCEEDED.

The dashboard summary gets all-time income and expenses plus the requested month's sums. Net balance and savings subtract expenses from income. Savings rate divides savings by monthly income only when income is positive; otherwise it returns null (unavailable). Negative savings and rates remain visible. Monthly series fill missing months with zero, never invented financial activity. Category shares divide actual monthly spending; independently rounded shares may total slightly above/below 100%.

Budget progress delegates to `BudgetService`; recent transactions delegate to `TransactionService`. This keeps the dashboard orchestration separate from feature rules and reuses pagination. No summary or budget totals are stored, so editing/deleting a transaction changes the next calculation.

### Example request flows

1. `GET /api/categories?type=EXPENSE` returns actual category IDs. POST a transaction with a selected `categoryId`: the controller validates it, the service checks matching types, JPA inserts the relationship, and the response includes a category DTO. Missing categories return 404; a type mismatch returns 400.
2. POST `/api/budgets` with `categoryId`, `year`, `month`, and `limitAmount`: the service confirms EXPENSE, prevents a duplicate period, saves, sums that month's expenses, and returns progress.
3. `GET /api/dashboard/summary?year=2026&month=11` calls database sums and returns all-time totals plus November figures. Dashboard endpoints never return JPA entities.

New transaction requests require categoryId; pre-existing rows receive categories automatically during migration. See the README for all payloads, endpoint filters, and copy-paste examples.

### Testing and debugging

Run `.\mvnw.cmd clean verify` with Java 21 for H2. To run on MySQL, use the README's isolated `TEST_DB_*` settings. The API test base deletes only test data and refuses MySQL database names without `_test`. It clears budgets before transactions before categories to respect foreign keys.

`FinanceMigrationTest` independently creates the V1 schema, inserts old-style rows, and upgrades to V3. It checks amounts, descriptions, IDs, all default category names, backfill, foreign keys, uniqueness, and CHECK constraints. Set `MIGRATION_TEST_DB_URL` to a second, newly created empty MySQL test schema to run that scenario on the real engine; do not reuse it for another migration-test run.

Milestone 2 verification: all 96 tests passed on H2, and all 96 passed on Docker MySQL 8.0. An initial MySQL-only test assertion assumed H2's exception subtype; it was corrected to verify the named CHECK constraint through the shared JDBC exception base. Both the schema and transaction fingerprint of the configured application database stayed unchanged. No Docker volume was removed and V1 was not modified. A packaged-JAR smoke test passed real HTTP CRUD flows and all five dashboard endpoints using isolated MySQL test data. Test schemas were created separately and retained; startup of the normal application will migrate its configured database.

For 400, inspect required fields, category/type matching, supported year ranges, and date ordering. For 409, inspect duplicates or category references. For unexpected schema startup errors, check Flyway's first failing SQL and `ddl-auto: validate`; do not enable Hibernate schema updates to hide a migration problem. Never log credentials or financial request bodies. Authentication and ownership checks are still required before deployment.

## Milestone 3: authentication and security

### Files and responsibilities

| Files under `src/main/java/com/fintrack/` | Responsibility |
| --- | --- |
| `user/User.java`, `UserRepository.java` | Persist name, normalized unique email, BCrypt hash, and created/updated timestamps |
| `user/UserService.java`, `UserController.java`, `user/dto/*` | Atomic registration, safe profile DTOs, and name/email updates with current-password confirmation |
| `user/validation/*` | Strong-password checks, including BCrypt's 72-byte UTF-8 limit |
| `auth/AuthController.java`, `auth/dto/*` | JSON registration/login, current profile, and CSRF-token endpoint |
| `security/SecurityConfiguration.java` | Security filter chain, BCrypt/provider, sessions, CSRF, logout, and exact-origin CORS |
| `security/SecurityUser.java`, `CurrentUser.java` | Principal with immutable database ID; resolve identity from Spring's authenticated context |
| `security/SecurityProblemHandler.java` | Safe JSON 401/403 responses from security filters |
| `category/DefaultCategories.java` | Seed 13 fresh owned categories inside registration's transaction |
| Existing financial entities/repositories/services | Store immutable owner relationships; scope reads, updates, deletes, lists, duplicates, sums, and analytics |
| Existing `exception/ApiExceptionHandler.java` | Handle controller/service authentication and authorization failures safely |

Resources: V4 adds users/ownership without changing V1-V3; application settings add cookie-only sessions, timeout, SameSite, UTC timestamps, and CORS allowlist. Security dependencies are Boot-managed. New tests cover authentication, cross-user access, cookie flags, and ownership migrations. Existing finance tests now run authenticated with CSRF.

### Authentication versus authorization

Authentication establishes who signed in. Authorization determines which records they may use. A session alone is not enough: every financial service must also query by the current principal's user ID. Request bodies never establish ownership.

`SecurityUser` extends Spring's UserDetails implementation and retains the database ID. The authentication manager erases its password hash after successful login. `CurrentUser` reads the trusted principal from `SecurityContextHolder`; it does not accept IDs from query parameters or headers.

### Passwords and user persistence

BCrypt is a one-way, salted password hash. Registration stores `passwordEncoder.encode(password)`; login verifies with `matches`, never by comparing plaintext or decrypting a hash. Cost 12 is used in application code. Only isolated test fixtures use a faster hash. Passwords are not trimmed; new values require upper/lower/digit/symbol, 12+ characters and at most 72 UTF-8 bytes. Login/profile confirmation enforce the same byte bound.

DTOs expose only ID, name, email and timestamps. Credential DTO `toString()` methods redact contents, and the entity hash getter is also `@JsonIgnore`. Do not log request bodies, credentials, or security-context internals.

`@PrePersist` initializes createdAt/updatedAt; `@PreUpdate` changes updatedAt. UTC JDBC timestamp handling makes Instant persistence predictable across MySQL and H2. Unique email constraints protect concurrent registration as well as service-level duplicate checks. Registration and category seeding share a transaction, so partial accounts do not remain if seeding fails.

### Session and authentication request lifecycle

```text
GET /auth/csrf -> anonymous session + masked CSRF token
POST /auth/login + cookie + CSRF + credentials
  -> Security filters validate CSRF
  -> AuthenticationManager -> DaoAuthenticationProvider -> UserDetailsService
  -> lookup normalized email -> BCrypt verifies password
  -> session strategy changes session ID and clears old CSRF token
  -> controller explicitly saves SecurityContext into the session
GET /auth/csrf -> fresh token for the authenticated session
GET /api/transactions + session cookie
  -> security restores principal -> controller -> service -> owner-scoped query
POST /auth/logout + cookie + fresh CSRF
  -> Spring logout filter clears authentication, invalidates session, expires cookie
```

A custom JSON login controller must explicitly run the session authentication strategy and save the security context. Setting a thread-local authentication alone would disappear after that request. Session ID rotation prevents fixation. Spring stores sessions in memory here; restart or inactivity expiry requires login again. Protected unauthenticated requests return JSON 401 rather than an HTML login redirect.

The JSESSIONID cookie is HttpOnly, Path=/, SameSite=Lax by default, and Secure on native HTTPS. A trusted TLS proxy needs an explicit Secure-cookie setting. The configured inactivity timeout defaults to 30 minutes. Cookie-only tracking prevents session IDs in URLs. Logout is a CSRF-protected POST handled by Spring Security, not an MVC logout method.

### CSRF and CORS

Browsers attach cookies automatically. CSRF protection proves an unsafe request also possesses the session's token. Clients first GET /api/v1/auth/csrf and send its returned header/token for POST, PUT and DELETE, including registration/login/logout. The default Spring XOR handler masks tokens; do not unmask or invent them. Authentication and logout invalidate old tokens, so fetch another. Missing/invalid tokens produce 403, even if authentication has not yet been checked.

CORS controls which browser origins may read/call this API across origins; it is not a replacement for authentication or CSRF. The default allowlist is empty. Explicit origins may use credentials; wildcard/path origins are rejected. See the README for Next.js credentials forwarding, same-site hostnames, token refresh, HTTPS Secure/SameSite=None deployment, and 401/403 handling.

### Ownership and safe legacy migration

Each financial entity has a lazy `@ManyToOne` User owner. Its join column is `user_id` and `updatable=false`: ordinary entity updates cannot transfer ownership. Nullable mapping exists only to preserve quarantined legacy rows.

V4 leaves all pre-existing owners NULL. No arbitrary account is created and no first user receives old records. API queries always include the authenticated owner's ID, so NULL records are invisible and excluded from all sums. Newly registered accounts receive separate default categories. Offline administrator assignment needs explicit identity verification, category mapping, conflict review, and a transaction/backup; no public claim endpoint is provided.

Category name uniqueness becomes (user_id, name_key, type). Existing type foreign keys remain, and new composite category/type/user keys prevent cross-user transaction/budget relationships at the database layer. Budget uniqueness is still category/year/month: owned categories already distinguish users.

For reads/updates/deletes, repositories use `findByIdAndOwnerId`; foreign IDs return 404 just like missing IDs. List specifications always add the owner predicate. All total/month/category SQL aggregations accept the server-derived owner ID. Budget calculations reuse the same scoped expense sum. `requireType` first finds the owned category, preventing another user's category from being assigned.

### Test, run, and debug

Run the README's Java 21/port 8081 startup and cookie-preserving PowerShell examples. Anonymous finance calls now correctly return 401; they are not public test links. Profile updates require the current password, and all writes need CSRF.

Run `.\mvnw.cmd clean verify`. Existing CRUD/financial tests keep their assertions but use owned fixtures, real security filters, and Spring Security test authentication/CSRF helpers. Dedicated authentication tests use real anonymous sessions/login and verify rotation, persistence, password erasure, logout and stale cookies. The real embedded-server test checks HttpOnly/Secure/SameSite response headers.

The ownership migration test upgrades V3 fixtures to V4, proves legacy rows and amounts survive with NULL owners, and checks owner FKs, per-owner category names, and unique emails. Set `OWNERSHIP_MIGRATION_TEST_DB_URL` to a separate fresh MySQL _test schema for the real-engine upgrade test. The original V1-to-V3 test intentionally remains targeted at V3 to preserve its earlier contract.

Common failures: 401 means missing/expired login (or invalid credentials); 403 often means stale/missing CSRF; 404 for a foreign record is intentional isolation; 409 means email/category/budget uniqueness or references. Use exactly the same cookie session when fetching CSRF and writing. Refresh CSRF after login/logout. For browser-only failures, check exact CORS origin, credentials:include, consistent hostname, and SameSite/Secure settings.

Production deployment still needs HTTPS, rate limiting, recovery/email verification policies as appropriate, and shared session storage for replicas. These are not claims that a local backend has been deployed.

### Milestone 3 verification

Executed Java 21 clean verify: 144 tests passed on H2. Executed verify against Docker MySQL 8.0 with separate API, finance-migration, and ownership-migration test schemas: all 144 passed, with zero failures/errors/skips. The executable JAR built successfully. A real HTTP smoke test using two synthetic accounts confirmed anonymous 401s, CSRF 403s, HttpOnly/SameSite cookies, session-ID rotation, registration/login/profile updates, cross-user 404s, isolated financial totals, logout invalidation and rejected CORS origins. The embedded-server test separately verified Secure/HttpOnly/SameSite=Strict configuration.

V1-V3 remain unchanged. Application schema/record fingerprints were identical before and after isolated MySQL verification. Test schemas were retained; no existing volume/database was reset and no Git commits or pushes were executed. Normal startup will apply V4 and quarantine legacy records as documented.

## Milestone 4 - Frontend and API integration

### Files and responsibilities

| Location | Purpose |
| --- | --- |
| frontend/package.json, package-lock.json, tsconfig.json, next.config.ts, postcss.config.mjs, eslint.config.mjs, components.json | Reproducible Next/TypeScript/Tailwind setup and source-owned UI conventions |
| frontend/.env.example, .gitignore | Server-only backend URL template; exclude credentials and generated output |
| frontend/src/app/layout.tsx, globals.css, icon.svg | Shared document, self-hosted typography, emerald theme tokens and icon |
| frontend/src/app/(auth)/* | Public login/registration pages and authentication layout |
| frontend/src/app/(app)/* | Protected workspace layout and thin route pages for five screens |
| frontend/src/app/api/[...path]/route.ts, src/lib/proxy.ts | Server route forwarding allowlisted API requests/cookies/CSRF to Spring |
| frontend/src/lib/api.ts, contracts.ts, validation.ts, format.ts, utils.ts | Typed requests, runtime response validation, form rules, exact MYR/date formatting and class composition |
| frontend/src/components/providers.tsx, auth/auth-provider.tsx, layout/app-shell.tsx | Query/theme context, current session state, navigation and account controls |
| frontend/src/hooks/use-finance.ts | Owner-scoped finance query keys and shared invalidation |
| frontend/src/components/ui/*, common/* | Reusable Radix dialogs, buttons, forms, states, confirmations, month picker and pagination |
| frontend/src/components/auth/*, dashboard/*, transactions/*, categories/*, budgets/*, settings/* | Interactive feature screens/forms and real charts |
| frontend/tests/*, vitest.config.ts, playwright.config.ts | Unit/component/API tests and real full-stack browser workflows |
| src/main/java/com/fintrack/transaction/TransactionController.java, TransactionFilter.java, TransactionService.java | Backward-compatible description search and server sorting |
| src/test/java/com/fintrack/transaction/TransactionSearchSortTest.java | Search, wildcard escaping, sorting, validation and ownership regression tests |

Root README contains startup, environment and test commands. App error/not-found pages provide useful recovery links. No database migrations changed.

### App Router, React and TypeScript

Next's App Router maps folders to URLs: dashboard/page.tsx serves /dashboard. A layout wraps related pages; route groups named (app)/(auth) organize code without appearing in URLs. Root page redirects to the dashboard. The dynamic api/[...path] route captures API path segments and runs on the Node server.

React components are reusable functions returning JSX. Props pass data/callbacks down; useState stores local form/dialog/filter state. Client components opt in with "use client" for events and hooks. Context providers share auth/theme/query state across screens. The protected layout waits for /auth/me before rendering financial content, but backend authorization still decides access on every request.

TypeScript interfaces/types describe DTOs and props during development. They do not validate a network response at runtime: Zod schemas check API payloads and form submissions. React Hook Form tracks fields and errors; zodResolver connects the schema. A mutation displays backend field/conflict errors without dismissing the form. Delete confirmations stay open when deletion fails.

### Request flow and session handling

```text
Browser form -> React Hook Form + Zod -> typed API client
  -> fetch /api/... with same-origin session cookie and CSRF header
  -> Next API route -> fixed-upstream proxy
  -> Spring Security authenticates session and checks CSRF
  -> controller validates DTO -> service verifies owner -> repository -> MySQL
  -> response DTO -> proxy relays cookie headers -> Zod validates response
  -> TanStack Query invalidates finance queries -> visible screens refresh
```

BACKEND_URL is server-only. The proxy rejects unsupported paths/foreign write origins, forwards only needed headers and preserves multiple Set-Cookie headers. It does not create identities or skip Spring's security. Because the browser talks to its own origin, default backend CORS need not change.

Login rotates the backend session; the client clears its old in-memory CSRF value and fetches another before the next write. Logout/expiry clear query caches. User IDs prefix finance query keys, preventing one account's cached totals appearing for another. Auth tokens/passwords never enter localStorage; theme preference may. A CSRF error clears the token and asks for a deliberate retry, rather than automatically replaying a financial mutation.

TanStack Query useQuery handles cached reads/loading/errors. useMutation handles writes; successful writes invalidate the current owner's finance queries. Query keys include filters/month/page so different views do not overwrite one another. Read failures have limited retries; mutations have none. Backend 401s trigger sign-in, while invalid login/current-password errors remain actionable form errors.

### Financial values and backend additions

Java BigDecimal remains authoritative. Monetary inputs are decimal strings with up to 17 integer digits and two fractional digits; lossless-json retains numeric response text when ordinary JavaScript parsing would lose cents. Intl.NumberFormat formats exact MYR strings. Recharts uses numeric coordinates only for drawing; displayed totals/percentages/statuses come from Spring. The budget bar clamps its visual width at 100%, while retaining the backend's actual percentage and NORMAL/WARNING/EXCEEDED status.

TransactionController adds optional search/sortBy/direction request parameters. Jakarta @Size bounds search; Spring converts Sort.Direction and rejects invalid enums. TransactionFilter's JPA Specification combines owner and existing filters with a lower-case description LIKE. It escapes %, _ and backslash so typed text searches literally. TransactionService accepts only known sortable fields, maps date to transactionDate and adds ID ordering for stable pages. Existing overloads/default id/DESC behavior are retained. No SQL or property path comes directly from unchecked user input.

### Run, test and debug

Follow README's two-terminal startup: Java 21/Spring on 127.0.0.1:8081 and Node 24/Next on 127.0.0.1:3000, with Docker MySQL on 3307. Register, add a category and expense, create a budget for that month, and verify dashboard updates. Category icons are presentation choices because existing DTOs do not store them.

Execute frontend lint, typecheck, test and build scripts. Unit tests isolate browser components/APIs; Playwright uses real Spring/MySQL sessions and must target a dedicated test schema. README shows separate test ports and database. Java tests still run through Maven and enforce cross-user isolation. Tests do not replace real application endpoints.

Common issues: a 503 means Next cannot reach Spring; 401 means sign-in/expiry; 403 often means stale CSRF; 409 explains a duplicate or referenced category. Empty dashboard cards must be distinguished from loading/error states. Month filters use local calendar dates to avoid UTC shifting dates. Keep Java 21 selected in Maven and use a supported Node release. Do not overwrite existing env files or reset the Docker volume to fix credentials.

Verification executed: 149 backend tests on H2 and 149 on isolated MySQL, 37 frontend unit/component tests, five real browser workflows, clean lint/TypeScript and successful production build. Browser coverage includes mobile/desktop, light/dark, CRUD/dashboard, CSRF, expired sessions and account switching. Application database fingerprints stayed unchanged during backend MySQL tests. Build output, SDKs, env credentials and browser artifacts remain ignored. No commits or pushes were executed.

Registration origin fix: Next development requests can use localhost internally while the browser uses 127.0.0.1. The proxy compares the browser Origin with the incoming Host (or explicit FRONTEND_ORIGIN), ignores forwarded-host headers and still rejects foreign origins. Seven proxy tests cover this behavior. Verified a valid same-origin/CSRF request reaches backend field validation (400 for an empty body), while a foreign origin remains 403. All 37 frontend tests passed; no test account was created in the application database for this check.

## Milestone 5: advanced features and deployment preparation

### Files and architecture

| Files | Purpose |
| --- | --- |
| savings/SavingsGoal.java, SavingsContribution.java, ContributionKind.java | Owned target and immutable allocation history entities |
| savings/*Repository.java, SavingsService.java, SavingsController.java, savings/dto/* | Paginated CRUD/history, atomic allocations and validated DTOs |
| db/migration/V5__add_savings_goals.sql, V6__add_user_preferences_and_session_version.sql | New tables, relationships, defaults and constraints without editing old migrations |
| user/*, user/dto/PreferencesRequest.java, PasswordChangeRequest.java | Saved theme/MYR display and authenticated password changes |
| security/SessionVersionFilter.java, ProxyAuthenticationFilter.java, ProductionConfiguration.java | Revoke old authentication; authenticate Next service; fail closed on unsafe production configuration |
| transaction/TransactionCsvService.java, TransactionExportController.java | Owner-filtered streaming UTF-8 CSV with spreadsheet-safe text |
| dashboard/dto/MonthComparisonResponse.java and existing dashboard service/controller | Exact current/prior month totals and deltas |
| health/HealthController.java | Minimal liveness and database readiness |
| frontend/src/components/savings/*, analytics/*, settings/security-preferences.tsx | Real goal/history/forms, analytics and account security UI |
| frontend/src/components/common/money-preferences.tsx and auth provider | Account-level exact RM/MYR formatting and persisted theme |
| frontend/src/lib/* and API proxy | New runtime schemas, validators, endpoints and safe CSV download |
| frontend/scripts/check-node.cjs | Explain unsupported Node versions before npm scripts run |
| Dockerfile, frontend/Dockerfile, application-prod.yml, deploy/*.env.example | Separate non-root container and production configuration templates |
| docs/ARCHITECTURE.md, DEPLOYMENT.md, SECURITY_REVIEW.md | Final request/schema/API map, hosting trade-offs and review/release limitations |

Tests cover new APIs, sessions/security, upgrade preservation, concurrency, CSV, frontend forms/preferences and real browser workflows. Existing shared UI/hooks are reused.

### Java and database concepts

BigDecimal performs exact decimal addition/subtraction/division. Contribution amounts are positive; kind determines addition or subtraction. Saved amount, history insertion and validation share one @Transactional service operation. An insufficient withdrawal or overflow throws InvalidRequestException and rolls back the whole operation.

@Lock(PESSIMISTIC_WRITE) asks the database to lock an owned goal row until the transaction ends. Two simultaneous withdrawals cannot both spend the same original balance. Updates/deletes acquire the same lock. The history table stores balanceAfter so each successful operation can be inspected; ordinary APIs cannot rewrite a historical entry.

@ManyToOne links goals to users and contributions to goals. Foreign keys preserve relationships; ON DELETE CASCADE removes only a deleted goal's history. CHECK constraints protect signs/types in SQL too. V5/V6 are new Flyway files; migrations already applied are immutable. Existing users get safe defaults. Goal status/progress are derived instead of accepting a client-reported balance.

CSV export uses a Writer and pages of 500 records instead of loading the entire table. A repeatable-read transaction gives the export one consistent snapshot. Quoting embedded quotes/newlines and escaping spreadsheet formula prefixes prevents descriptions being executed as formulas. UTF-8/BOM supports non-ASCII category names; exact decimals use toPlainString.

A Java record is a concise immutable DTO. Generic SavingsPage<T> represents the same pagination structure for goals and history without duplicating fields. Jakarta annotations validate money/string/date ranges before service execution. All record IDs still require owner-scoped lookup; existence alone never grants access.

Password changes compare the current password through PasswordEncoder.matches, encode the new value and increment passwordVersion. SecurityUser captures that version at login. A OncePerRequestFilter rejects a principal when its version no longer matches the persisted user, so all older sessions expire on their next request. Profile/preferences/password updates lock the user row to avoid overwriting concurrent password state.

### Frontend interaction

Goal/contribution forms use React Hook Form + Zod, display field/server errors, disable pending submissions and invalidate the signed-in owner's finance queries on success. A contribution dialog pages actual history. Failed withdrawals keep the form/history visible. Goal calculations and analytics values come from Spring; Recharts converts only drawing coordinates to Number.

Settings persists preferences through the API. AuthProvider synchronizes the saved theme and MoneyDisplayContext; useMoney formats exact decimals as RM or MYR. Both are the same currency. Password changes clear cached auth and return to login after the server invalidates sessions. CSV download uses a Blob/object URL, never localStorage, and exports all matching owned records rather than only the table page.

Analytics reuses monthly/category/budget endpoints and adds one comparison endpoint. January compares with December of the previous year. Empty data shows zeros/empty states from persisted queries; there are no fabricated growth figures.

### Production preparation and debugging

Spring @Profile("prod") selects TLS/cookie/logging restrictions separately from loopback development. @Configuration validation prevents startup with insecure cookies, a non-verified MySQL URL or missing/placeholder service secret. The Next deployment flag similarly requires a pinned HTTPS origin and secret. The shared service key authenticates the proxy, but does not replace user sessions, ownership or CSRF.

Docker uses a build stage and smaller non-root runtime. Health checks expose UP/DOWN only. A healthy process is not proof of HTTPS, backups or business correctness. Use one backend instance until choosing shared session storage; never assume a container makes in-memory sessions persistent.

Use README's Java 21/Node 24, MySQL and two-server setup. A 503 usually means Spring is stopped, a wrong BACKEND_URL, or incomplete production variables. A 403 may mean stale CSRF, origin mismatch or wrong proxy key. A 401 after password change is intentional. An invalid allocation is 400; foreign goals are 404. Windows cannot replace a running JAR: stop the owning backend before packaging. Do not reset MySQL to fix a build or credential problem.

See ARCHITECTURE.md for exact APIs/relationships, DEPLOYMENT.md for migration/backup/hosting trade-offs, and SECURITY_REVIEW.md for deployment requirements. No cloud deployment, paid resources, commits or pushes are performed by these instructions.

### Executed Milestone 5 verification

Java 21: 168 tests passed on H2 and 168 on isolated Docker MySQL, including new V4-to-V6 preservation and concurrent-withdrawal/export-boundary tests. Frontend: 44 tests and six actual browser workflows passed. ESLint, TypeScript, JAR, Next production and both Docker builds passed. Local container smoke checks verified non-root users, readiness, stylesheet serving and origin/CSRF integration. The production frontend npm audit reported zero known vulnerabilities.

The final standalone start helper copies static files into the generated standalone server directory and selects loopback/port without the unsupported next start warning. It is exercised by the real browser suite. Original records survived local V5/V6 startup after an ignored backup; no test financial records were inserted into the personal database. No deployment, staging, commits or pushes occurred.
