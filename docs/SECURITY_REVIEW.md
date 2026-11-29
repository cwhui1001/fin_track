# Milestone 5 security review

Review date: 2026-11-29. This is an implementation review and test record, not a penetration-test certification or approval to deploy.

## Implemented and checked

- Existing Spring Security remains the authorization boundary: anonymous finance reads return 401; writes require the session's CSRF token.
- Per-user ownership applies to goal CRUD/history/allocations, CSV exports and analytics, as well as existing finance APIs. Foreign goal IDs return 404; users cannot assign owners through DTOs.
- Contributions/withdrawals run with a pessimistic goal lock and atomic history update. Underflow/overflow and concurrent overspending are rejected. They never modify transactions.
- Password changes verify the current password, enforce strength/UTF-8 BCrypt limits, store a new cost-12 hash and increment a persistent password version. Older sessions are rejected on their next request. Account writes use row locks so profile/preference changes cannot overwrite a concurrently changed hash/version.
- Credential DTO string representations redact passwords. Response DTOs never expose hashes/password versions. Unexpected errors log exception class only, without request bodies or private finance details.
- Same-origin proxy checks use the incoming Host (or pinned production origin), never arbitrary forwarded-host headers. Production requires an exact HTTPS frontend origin, explicit backend URL and server-only proxy secret. Browser-supplied secret/identity headers are not forwarded.
- Backend production profile requires Secure HttpOnly cookies, MySQL certificate/hostname verification and a non-placeholder proxy secret. Service-key comparison uses MessageDigest.isEqual. CSRF remains required in addition to the service key.
- Cookie tracking is session-only, with SameSite=Lax and default 30-minute expiry. Login rotates the session ID; logout invalidates it. No auth secrets are written to localStorage; theme preference may be.
- JPA parameters and validated sort-field allowlists prevent unchecked SQL/property construction. CSV applies quote escaping and formula-prefix handling, UTF-8 BOM and owner/date filters.
- Public liveness/readiness endpoints return only UP/DOWN. Production SQL/bind logging is disabled; frontend responses include defensive browser headers.
- Non-root Java/Node runtime images exclude local env files, SDKs, source control and generated host output.
- Spring Boot was updated from 3.5.7 to the latest available 3.5 patch on Maven Central, [3.5.16](https://spring.io/blog/2026/06/25/spring-boot-3-5-16-available-now/). This preserves the existing API/framework generation; it is not a claim of ongoing upstream support or absence of backend CVEs.
- npm audit --omit=dev reported zero known production frontend vulnerabilities. Dependencies remain lockfile-pinned. This audit does not cover JVM/base-image vulnerabilities or establish future safety.

## Tested boundaries

Automated tests cover anonymous access/CSRF, cross-user access, cookie flags, invalid credentials and password changes, stale principals, production configuration guards, proxy-key enforcement/origin rejection, SQL constraint preservation, exact large values, allocation concurrency and CSV sanitization/chunk boundaries. Real browser tests use isolated MySQL data and exercise actual session/CSRF flows.

No secrets, build output or database dumps are intended for the commit plan. A final Git candidate scan compares contents with existing database passwords without printing them. No Git staging, commits, pushes, publishing or paid resources are authorized by this document.

## Required deployment decisions

Configure HTTPS and a trusted gateway with auth/export abuse controls and body/connection limits. Restrict public backend access, rotate the proxy secret through secret managers, and verify real database CA trust. Choose an actively supported Spring version/support arrangement and run a current JVM/container/dependency advisory scan before release. Pin reviewed image digests.

Sessions remain in process: use one backend instance or deliberately configure a shared session store/sticky routing. Password versioning revokes old authentication but does not replicate sessions. Backup/restore drills, monitoring, alerting, recovery/email verification policies and nonce-based CSP are deployment work described in DEPLOYMENT.md. No cloud environment or real HTTPS certificate has been provisioned/tested.
