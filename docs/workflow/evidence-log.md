# Clothing Finder — Workflow Evidence Log

Purpose: Record actual implementation and verification evidence.

Rule: Never replace missing evidence with assumptions or planned test results.

## 1. Project baseline

| Field | Value |
|---|---|
| Project | Clothing Finder |
| Repository | clothing-finder |
| Phase | Phase 01 |
| Baseline | D4 corrected 16-slice baseline |
| Accepted ADRs | ADR-001 through ADR-005 |
| Log status | Initialized |
| Development mode | One shared physical PC; sequential operators only |
| Shared environment | One IDE, repository, development environment and PostgreSQL development database |

## 2. Existing environment evidence

Previously reported checks, pending fresh reproduction:

| Check | Previously reported result |
|---|---|
| Python dependency check | No broken requirements found |
| Django system check | No issues |
| Django migration check | Passed |
| Git whitespace check | Passed |
| backend/.env ignore check | Confirmed ignored |
| PostgreSQL test database create/destroy | Completed |
| Android Gradle smoke build | Successful |
| Android Kotlin compilation | Successful |
| Android Compose smoke build | Successful |
| Android APK installation | Successful after emulator/storage issue |
| Actual Clothing Finder Android build | Not established by smoke-test evidence |

These records are historical reports, not proof of current feature acceptance.

Current Phase 01-A reconciliation evidence (26 November 2026):

| Check | Actual result |
|---|---|
| Branch/status inspection | `dev/zain`; existing modified and untracked files preserved |
| Django system check | Passed with no identified issues |
| Django test discovery | Zero tests found; `NO TESTS RAN` |
| Python dependency integrity | No broken installed requirements found |
| Android/Gradle inspection | Placeholder directories only; no Gradle project or Clothing Finder Android build |
| Secret ignore check | `backend/.env` ignored; `.env.example` intentionally available |
| Database configuration inspection | Existing Django configuration uses PostgreSQL; no migrations run |

These are repository/environment observations, not feature acceptance or NFR evidence.

## 2A. Phase 01 authentication decision evidence

Owner-approved documentation decisions recorded for S-04:

- Custom Django user model.
- JWT API authentication.
- Required email verification.
- Manual Google linking for existing users through authenticated Account Settings.
- No automatic linking based on matching email addresses.
- Verified Google sign-in may create a new account when no identity/account collision exists.
- At Phase 01-B, JWT timing/refresh/revocation, verification expiry and recovery limits were pending; Phase 01-C later resolves those defaults. Exact SMTP/OAuth configuration and remaining link-error presentation stay gated.

Evidence status: documentation decision only; no authentication code, dependency, migration, database table or test evidence exists yet.

## 2B. Phase 01-B operational decision evidence

Owner-approved documentation decisions:

- Initial real email uses an existing SMTP account; credentials stay in environment variables.
- Automated tests use console/in-memory email and send no real messages.
- No paid transactional email provider is approved initially.
- Serper use is limited to the free allowance; paid credits and automatic upgrades are prohibited without explicit owner approval.
- Serper credentials remain server-side; usage and remaining allowance are reported where available.
- Codex must propose a small representative Pakistani clothing-retailer sample with domains, discovery evidence, access status, extraction feasibility and limitations.
- Human approval is required before live extraction, and access restrictions must not be bypassed.

Evidence status: operating decisions only; no live Serper query, retailer extraction, SMTP message, dependency installation or implementation test has been executed.

## 2C. Phase 01-C approval and migration-gate evidence

Owner-approved documentation decisions recorded on 26 November 2026:

- Limited S-04 Foundation before S-02.
- Revised order: S-04 Foundation -> S-02 -> remaining S-04 -> S-01 -> S-03 -> Phase 01 integration.
- SAPPHIRE, Outfitters and Khaadi as validation candidates, with separate approval still required before live extraction.
- All Phase 01-C S-02 technical defaults and S-04 security defaults.
- Logout-all-devices deferred.
- Password-reset tokens are single-use; replacement revokes older unused reset tokens, and successful reset revokes all outstanding reset and refresh tokens for the account.
- Rotated refresh-token reuse is rejected through blacklisting; token-family compromise detection and descendant-family revocation are not claimed.
- S-02 supplies freshness metadata/contracts; S-03 owns refresh triggering and orchestration.

Read-only checks performed:

| Check | Command | Actual result |
|---|---|---|
| Project migration-file inventory | `find backend -path '*/migrations/*' -type f` with virtual-environment results distinguished | No project-authored migration files found |
| Configured PostgreSQL migration plan | `backend/.venv/bin/python backend/manage.py showmigrations --plan` | Applied: `contenttypes` 0001-0002, `auth` 0001-0012, `admin` 0001-0003 and `sessions` 0001 |

Migration safety conclusion: the shared database is not an untouched pre-migration database. No migration was generated or run during this audit. The S-04 Foundation is blocked until the owner approves a safe development-database reset/rebuild or another reviewed custom-user recovery procedure.

Evidence status: approvals and read-only inspection only. No application/test code, dependency, migration, database state, live retailer access, staging or commit evidence was created.

## 2D. Phase 01-C development database rebuild evidence

Date: 26 November 2026
Active operator: Codex, single authorized database-rebuild task
Starting branch/revision: `dev/zain` at `211c73615f22319934bcc4270a33b75f33265f55`

Owner authorization covered backup creation, restore verification, removal of the task-created verification database, and safe reset/rebuild of the exclusive disposable `clothing_finder` development database. Migration generation and execution were explicitly prohibited.

Pre-reset evidence:

- Configured and connected database: local PostgreSQL `clothing_finder`, port 5432, owner `clothing_finder`.
- Encoding/locale: `UTF8`, collation `C`, character classification `C`.
- Accessible non-system schemas: `public` only.
- No active Django server, PostgreSQL CLI client or other connection to `clothing_finder` was found.
- `clothing_finder_restore_check` did not exist.
- Counts matched the approved safety report: `auth_permission=24`, `django_content_type=6`, `django_migrations=18`; all seven other framework tables had zero rows. No application tables or user data existed.

Backup and restore verification:

- Backup: `/private/tmp/clothing-finder-db-backup/clothing_finder-20261126-043603.dump`
- File protection: mode `0600`; containing directory mode `0700`.
- Size: 30,505 bytes.
- SHA-256: `5d23416a7e55372bca1ad73d4b22ff722f139c9251c9b6d0f05a72b9c76feea2`.
- `pg_restore --list` succeeded; archive is PostgreSQL 17.12 custom format with 81 TOC entries.
- Restore into newly created `clothing_finder_restore_check` completed with `--exit-on-error`.
- Restored encoding/locale and every table count matched the original exactly.
- The task-created verification database was dropped after successful comparison and its absence was confirmed.

Reset/rebuild result:

- Dropped only `clothing_finder` after successful restore verification.
- Recreated it with owner `clothing_finder`, `UTF8` encoding, `C` collation and `C` character classification using `template0`.
- Django connected successfully.
- Post-reset non-system table count: zero.
- `backend/manage.py check`: passed with no issues.
- `backend/manage.py showmigrations --plan`: all 18 built-in Django migrations displayed as unapplied (`[ ]`).
- No `migrate`, `makemigrations` or schema-initializing command was run.

Recovery backup retention: keep the verified backup at the path above until the S-04 Foundation migration baseline receives human acceptance.

Remaining gate: the database reset blocker is resolved. S-04 Foundation application/test implementation, migration generation and migration execution remain unauthorized pending separate human approval.

## 3. Slice evidence template

Copy this section for every implementation attempt.

### Slice: S-XX — Name

- Assigned member:
- Current status:
- Date:
- Active operator/member:
- Starting branch/revision:
- Pre-existing working-tree changes:
- Requirements:
- Acceptance criteria:
- Source documents loaded:
- Dependencies:
- HITL/AFK classification:
- Approval gates:

#### Implementation
- Files inspected:
- Files created:
- Files modified:
- Implementation summary:

#### Tests
| Test | Command | Expected result | Actual result |
|---|---|---|---|
| | | | |

#### Verification
- Build:
- Unit tests:
- Integration tests:
- Edge cases:
- Security checks:
- Accessibility checks:
- Performance checks:

#### Review
- Reviewer:
- Decision: ACCEPT / REVISE / REJECT
- Reason:
- Required corrections:

#### Integration
- Integrated:
- Commit:
- Branch:
- Integration checks:
- Evidence references:

#### Shared-PC handover
- Ending Git status:
- Files intentionally left uncommitted:
- Next operator:
- Handover notes:
- Concurrent edits confirmed absent:

#### Outstanding work
- Blockers:
- Unresolved decisions:
- Follow-up actions:

## 4. Batch completion report

- Batch:
- Four assigned slices:
- Acceptance status:
- Test evidence:
- Integration status:
- Human decisions:
- Unresolved blockers:
- Group Contribution Log updated:
- Master plan version:

## 5. Evidence integrity

1. Record exact commands.
2. Record actual outputs and failures.
3. Identify smoke tests separately from application tests.
4. Never report an unexecuted test as passed.
5. Record environment limitations.
6. Preserve failed test history when a correction is made.
7. Link evidence to the relevant slice and commit.
8. Use one active operator/task at a time and record controlled handovers.
9. Record Git status and diff checkpoints before and after each slice.

## S-02 — Fixture-backed vertical slice implementation

- Date: 26 November 2026
- Active operator: Codex; single shared-PC task
- Starting revision: `cfff4d3006ba0235afefd04ab1b67b58877f64b1` (`feat: establish S-04 account foundation`)
- Status: Implementation complete; human acceptance pending
- Requirements: FR-04, FR-12, FR-13; applicable NFR-01/NFR-04 boundaries
- External-access boundary: no live Serper request, retailer extraction or paid API usage; SAPPHIRE, Outfitters and Khaadi remain disabled candidates

### Implementation evidence

- Added centralized Django catalog ownership for sources, listings, purchase routes, provenance facts and source-check attempts.
- Added Serper request construction for `https://google.serper.dev/search`, `gl=pk`, `num=10`, `page=1` and optional city context, with server-side credential and allowance gates.
- Added structured-data-first extraction, normalization, truthful missing/conflicting fact handling, HTTPS/443 URL policy, SSRF checks, redirect and response-size limits, controlled concurrency and worker-only transient retries.
- Added PostgreSQL migration `catalog.0001_initial`, applied it to `clothing_finder`, and seeded two deterministic local fixture listings plus three disabled retailer candidates.
- Added public paginated listing/detail APIs and local fixture image endpoints.
- Added the Kotlin/Jetpack Compose Android application with list/detail states, image rendering, price/stock uncertainty, conflict disclosure and external online/store route intents.

### Executed validation

| Test | Actual result |
|---|---|
| Catalog RED phase | Expected import/missing-module failures; test discovery and environment were valid |
| `backend/.venv/bin/python backend/manage.py test apps --noinput -v 1` | PASS: 45 tests, 0 failures/errors; isolated PostgreSQL test database destroyed |
| Django check / migration drift / dependency integrity | PASS: 0 issues; no model changes; no broken requirements |
| Android JVM tests and debug/test APK assembly | PASS: Gradle build successful |
| Android static Compose instrumentation | PASS: 2 tests, 0 failures/errors |
| Android live fixture flow | PASS: 1 test; emulator loaded Django fixtures and verified detail uncertainty, conflict and store route |
| Complete Android instrumentation suite | PASS: 3 tests, 0 failures/errors (2 state tests plus live Django fixture flow) |
| Android lint | PASS build; warnings remain advisory (version/update and project-resource recommendations), no lint error blocked the build |

Additional environment evidence:
- A screenshot confirmed the installed app rendered both fixture listing cards and their image payloads. The API-34 emulator also displayed an unrelated Pixel Launcher ANR dialog; the Clothing Finder process did not report a fatal exception.
- A later experimental assertion that expected an external `ACTION_VIEW` while the emulator was offline failed as expected because the implementation took its offline-warning branch; the experimental test/refactor was reverted.
- A subsequent cold-emulator aggregate rerun aborted because the emulator system crashed during startup. This environment failure is not counted as passing evidence and did not replace the earlier completed 3/3 instrumentation run against the final production/test behavior.
- External destinations were not claimed to have opened successfully; final human acceptance should exercise both an online purchase route and Google Maps with a stable networked emulator/device.

### Performance measurement

- Measured 100 rendered listing-API requests against the local fixture database through DRF: p50 9.699 ms, p95 23.680 ms, maximum 96.104 ms.
- This confirms the local persisted-fixture API path is comfortably below five seconds, but it does not prove NFR-01 for real discovery/extraction or external network conditions.

### Database state

- Applied migrations include `catalog.0001_initial` without fake migration use.
- Fixture state: 4 sources, 2 listings, 2 purchase routes, 1 provenance fact and 0 source-check attempts.
- No shared-development user or unrelated application data was modified.

### Restrictions and remaining gates

- S-03 freshness triggering/orchestration was not implemented; S-02 supplies only the shared timestamp and attempt contracts.
- No S-01 or remaining S-04 implementation was started.
- Live extraction for each candidate retailer requires explicit human approval and a new access/permission validation record.
- NFR-01 is not claimed from deterministic local fixture testing; representative search/retrieval measurement requires an approved live-source test plan.
- No S-02 files were staged, committed or pushed.

## S-04 — Remaining authentication implementation

- Date: 27 November 2026
- Active operator: Codex; single shared-PC task
- Starting revision: `cfff4d3006ba0235afefd04ab1b67b58877f64b1`, with the uncommitted S-02 acceptance candidate preserved
- Status: Implementation complete; human acceptance pending
- Requirements: AC-09.8–AC-09.18 and the approved Phase 01-C security defaults

### Implementation

- Added enumeration-resistant email/password registration, required email verification/resend, verified login, JWT refresh rotation/blacklisting, logout, password recovery/reset and authenticated profile APIs.
- Added database-backed single-use verification/reset tokens, cooldown/rate-attempt records and password-reset revocation of outstanding reset and refresh tokens.
- Added Google ID-token verification through `google-auth`, new-account sign-in, collision rejection and authenticated manual linking without email-match auto-linking.
- Added Android registration, login, verification, recovery, reset and Account Settings screens, Credential Manager integration, encrypted Android-Keystore JWT storage and immutable-user-ID session namespacing.
- Preserved guest listing browsing and existing S-02 behavior.

### TDD and validation

- Backend RED: authentication API test module initially failed because the approved token/identity models were absent.
- Backend focused GREEN: 10 authentication API tests passed after correcting a transaction-handling defect in Google-link collision handling; two further security cases passed in the aggregate run.
- Backend aggregate: 57 tests passed, zero failures/errors, using an isolated PostgreSQL test database.
- Android RED: authentication repository/view-model tests failed to compile because the approved auth contracts were absent.
- Android GREEN/regression: 7 JVM tests passed; debug APK and Android-test APK assembled successfully.
- Django checks, migration drift and dependency integrity passed.

### Migration evidence

- Reviewed and applied `accounts.0002_authrequestattempt_googleidentity_emailactiontoken`.
- Applied SimpleJWT blacklist migrations `token_blacklist.0001` through `0013`.
- No fake migrations were used.

### Remaining deployment/acceptance gates

- Supply the owner-controlled `JWT_SIGNING_KEY`, SMTP settings and Google server OAuth client ID through environment/deployment configuration.
- Real SMTP delivery and Google Credential Manager/OIDC require configured external credentials and human integration verification; automated tests used in-memory email and mocked verified Google claims.
- Stable-device Android UI acceptance remains required; no paid authentication platform was introduced.
- No files were staged, committed or pushed.

## S-01 — Search and deterministic AI-assisted summarization implementation

- Date: 27 November 2026
- Active operator: Codex; single shared-PC task on `dev/zain`
- Starting revision: `cfff4d3006ba0235afefd04ab1b67b58877f64b1`, with uncommitted S-02 and S-04 changes preserved
- Status: Implementation complete; human acceptance pending (`Under Review`)
- Requirements: FR-01 (AC-01.1–AC-01.5), FR-03 (AC-03.1–AC-03.6); FR-02 remains conditional and disabled

### Implementation

- Added centralized catalog read gateway `apps.catalog.services.search.get_eligible_listing_candidates` enforcing FR-04 eligibility and BR-01 non-clothing exclusion without duplicating retrieval or ORM queries in `apps.discovery`.
- Added `apps.discovery` (`SearchOptionsView`, `ClothingSearchView`, `SearchRequestSerializer`, `execute_clothing_search`) supporting predefined styles, written style descriptions, optional occasion/budget/city inputs, preserved entered criteria, closest-alternative labelling with unmet criteria, preference-conflict detection without silent modification, and excluded-term handling.
- Added provider-independent `SearchSummarizer` interface and `DeterministicMockSummarizer` in `apps.discovery.services.summarizer` with sanitized non-personal `SummarizationInput` (no user/account fields or external/paid AI calls).
- Kept FR-02 AI-assisted style clarification explicitly gated/disabled (`FR02_CLARIFICATION_ENABLED = False`).
- Added Android search DTOs, Retrofit `SearchApi`, `SearchRepository`, `SearchViewModel` (with offline guard and client validation), `SearchScreen`, and navigation entry from `ListingListScreen` while preserving S-02 list/detail and S-04 auth flows.
- No database migrations were added or modified.

### TDD and validation

- Backend RED: 11 newly written tests in `apps.catalog.tests.test_search_gateway` and `apps.discovery.tests` failed as expected before implementation (`ImportError` / unregistered `discovery` namespace).
- Backend GREEN/regression: `JWT_SIGNING_KEY=... backend/.venv/bin/python backend/manage.py test apps --noinput -v 2` passed 72 tests (0 failures, 0 errors), covering S-04, S-02, and S-01.
- Django checks: `manage.py check`, `makemigrations --check --dry-run`, and `python -m pip check` all passed with no issues or schema drift.
- Android RED: `SearchDtoTest`, `SearchRepositoryTest`, and `SearchViewModelTest` failed to compile before S-01 Android contracts existed.
- Android GREEN/regression: `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" ./gradlew testDebugUnitTest assembleDebug assembleDebugAndroidTest lintDebug --offline` succeeded (`BUILD SUCCESSFUL`); 14/14 JVM unit tests passed (0 skipped, 0 failures, 0 errors); debug APK, androidTest APK, and lint succeeded.
- Live HTTP integration check against local Django `runserver` + PostgreSQL fixtures confirmed `GET /api/v1/search/options/` (200, `fr02_enabled=False`), `POST /api/v1/search/` exact match (200, 172 ms), budget conflict / closest alternative (200, 63 ms), city match (200, 75 ms), empty no-results (200, 210 ms), and invalid empty request (400).

### Remaining gates and notes

- Android instrumentation tests (`SearchScreensTest` and `LiveApiFlowTest`) compiled into the debug androidTest APK (`assembleDebugAndroidTest`), but no Android device/emulator was booted or attached (`adb devices` showed none) to execute on-device instrumentation in this session.
- FR-02 clarification remains disabled pending identifiable client approval evidence.
- Live AI summarization provider, privacy policy, and live retailer extraction remain unapproved and unused.
- No files were staged, committed, or pushed.

### Shared-PC handover (pre-S-03 checkpoint)

- Starting / base `HEAD` revision: `cfff4d3006ba0235afefd04ab1b67b58877f64b1` on branch `dev/zain`.
- Uncommitted working-tree ownership preserved:
  - S-02 (`Under Review`): `apps/catalog/*` (except `services/search.py` and `tests/test_search_gateway.py`), `android/` listing/detail/Gradle baseline.
  - S-04 (`Under Review`): `apps/accounts/*`, `backend/requirements.txt`, `backend/.env.example`, `android/` auth package/tests.
  - S-01 (`Under Review`): `apps/catalog/services/search.py`, `apps/catalog/tests/test_search_gateway.py`, `apps/discovery/*`, `config/settings.py`, `config/urls.py`, Android search DTOs/API/repo/VM/UI/tests, `plan.md`, `docs/workflow/evidence-log.md`, `docs/workflow/plan-history.md`.
- Next slice: S-03 (Listing Freshness — FR-13, NFR-04; Member D).
- Do not repeat or overwrite: S-01 search/summarizer, S-02 catalog models/contracts (`last_successful_source_check_at`, `SourceCheckAttempt`), or S-04 auth/migrations; do not modify `backend/.env` or run destructive `git reset`/`git clean`.

---

## S-03 Listing Freshness — Implementation Evidence

### Session details

| Field | Value |
|---|---|
| Date | 2026-11-27 |
| Branch | dev/zain |
| Base HEAD | cfff4d3006ba0235afefd04ab1b67b58877f64b1 |
| Operator | Antigravity (Gemini 2.5 Pro) + Antigravity (continuation) |
| Slice | S-03 — Listing Freshness (FR-13, NFR-04) |
| Status | Under Review |

### Files created

| File | Purpose |
|---|---|
| `backend/apps/catalog/services/freshness.py` | S-03 service: `needs_refresh()`, `_perform_refresh()`, `attempt_refresh_async()` |
| `backend/apps/catalog/tests/test_freshness.py` | 17 TDD tests covering eligibility, attempt lifecycle, failure safety, API contract, async spawn |

### Files modified

| File | Change |
|---|---|
| `backend/apps/catalog/views.py` | `ListingViewSet.retrieve` override: fetches listing once, checks `needs_refresh`, fires `attempt_refresh_async` non-blocking |

### S-03 behavior implemented

- `needs_refresh(listing)`: returns True when listing has ≥1 usable ONLINE route AND source is APPROVED + extraction_enabled AND `last_successful_source_check_at` is None or >24 h old.
- `_perform_refresh(listing_id)`: creates `SourceCheckAttempt(STARTED)` → calls `SafeFetcher.fetch()` + `persist_extracted_listing()` → updates attempt to SUCCEEDED or FAILED; failed refresh never advances `last_successful_source_check_at`.
- `attempt_refresh_async(listing)`: spawns `threading.Thread(daemon=True)` — non-blocking, does not delay detail-view response.
- `ListingViewSet.retrieve`: calls `get_object()` once, serializes, checks `needs_refresh`, conditionally fires async refresh, returns response.
- No new migrations — `SourceCheckAttempt` model already in `catalog.0001_initial`.
- No live retailer extraction — fixture source (`test.example.pk`) used only in tests.

### TDD evidence

Red phase: 3/17 initial failures were reproduced and diagnosed:
1. `test_success_records...` — patch target `apps.catalog.services.fetcher.SafeFetcher` bypassed the local name in `freshness` module; fixed by patching `apps.catalog.services.freshness.SafeFetcher`.
2. `test_failure_records...` — same wrong patch target; fixed likewise.
3. `test_attempt_is_created_as_started_before_fetch` — test captured Python object reference which was mutated by `attempt.save()` in finally block; fixed by capturing `outcome` kwarg value at creation time, not the mutable object.

Green phase: All 17 tests pass after fixes.

### Commands executed

```
JWT_SIGNING_KEY=... manage.py test apps.catalog.tests.test_freshness --noinput -v 2
→ Ran 17 tests in 2.910s — OK

JWT_SIGNING_KEY=... manage.py test apps --noinput -v 2
→ Ran 89 tests in 61.457s — OK

JWT_SIGNING_KEY=... manage.py check
→ System check identified no issues (0 silenced)

JWT_SIGNING_KEY=... manage.py makemigrations --check --dry-run
→ No changes detected

pip check
→ No broken requirements found

JAVA_HOME=... ./gradlew testDebugUnitTest assembleDebug lintDebug --offline
→ BUILD SUCCESSFUL in 14s — 54 actionable tasks: 1 executed, 53 up-to-date
```

### Regression

| Suite | Tests | Result |
|---|---|---|
| Backend (all apps) | 89 | ✅ All pass |
| Android JVM unit tests | UP-TO-DATE | ✅ BUILD SUCCESSFUL |
| Android lint | UP-TO-DATE | ✅ BUILD SUCCESSFUL |

### Remaining gates

- Human acceptance review required before marking S-03 Accepted.
- FR-02 clarification remains disabled (`FR02_CLARIFICATION_ENABLED = False`).
- FR-07 remains conditional, not activated.
- Live retailer extraction on SAPPHIRE/Outfitters/Khaadi remains gated (all `extraction_enabled=False`).
- NFR-04 measurement evidence (100% qualifying refresh attempts) requires production/emulator-connected instrumented testing against a live backend with approved extraction sources.
- No files staged, committed or pushed.

### S-03 Audit Remediation & NFR-04 Measurement Update (2026-11-27)

- **Files updated:**
  - `backend/apps/catalog/services/freshness.py` — added in-flight per-listing deduplication (`_in_flight_lock`, `_in_flight_listings`, active `STARTED` check), `expire_abandoned_attempts()` (`STALE_STARTED_TIMEOUT = 30s` → `FAILED` / `AbandonedAttempt`), `NormalizationRejected` `FAILED` handling when `persist_extracted_listing()` returns `None`, and `_perform_refresh_thread()` (`connections.close_all()` cleanup).
  - `backend/apps/catalog/services/retrieval.py` — added optional `record_attempt=True` parameter to `persist_extracted_listing()` so S-03 passes `record_attempt=False` (preventing duplicate `SourceCheckAttempt` rows) while preserving S-02 retrieval behavior.
  - `backend/apps/catalog/tests/test_freshness.py` — expanded from 17 to 22 tests covering single-attempt enforcement, normalization-rejection `FAILED` recording, concurrent refresh deduplication, abandoned `STARTED` cleanup, and deterministic fixture-backed NFR-04 integration measurement (`TransactionTestCase`).
- **NFR-04 deterministic fixture-backed measurement (`Nfr04MeasurementIntegrationTests`):**
  - Qualifying stale (`>24h`) and missing-timestamp (`None`) eligible online detail requests: **4** (2 missing, 2 stale).
  - Initiated `SourceCheckAttempt` records for qualifying requests: **4** (`4 / 4 = 100.0%`).
  - Non-qualifying control detail requests (1 fresh `<=24h`, 1 store-only, 1 candidate source): **3** requested, **0** attempts initiated.
  - Concurrent detail requests for the same listing: **2** requests → **1** spawned thread, **1** `SourceCheckAttempt`.
- **Verification commands executed after final edit:**
  - `JWT_SIGNING_KEY=... backend/.venv/bin/python backend/manage.py test apps.catalog.tests.test_freshness --noinput -v 2` → `Ran 22 tests in 4.029s — OK`
  - `JWT_SIGNING_KEY=... backend/.venv/bin/python backend/manage.py test apps --noinput -v 2` → `Ran 94 tests in 105.320s — OK`
  - `JWT_SIGNING_KEY=... backend/.venv/bin/python backend/manage.py check` → `System check identified no issues (0 silenced).`
  - `JWT_SIGNING_KEY=... backend/.venv/bin/python backend/manage.py makemigrations --check --dry-run` → `No changes detected`
  - `backend/.venv/bin/python -m pip check` → `No broken requirements found.`
  - `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" bash -c 'cd /Users/osamao/Desktop/clothing-finder/android && ./gradlew testDebugUnitTest assembleDebug lintDebug --offline'` → `BUILD SUCCESSFUL in 16s`
- **Remaining limitations:**
  - `AC-13.5` (offline viewing of stored `last_updated_date`) remains deferred to S-06 Room caching.
  - Live retailer extraction remains disabled (`extraction_enabled=False` on all Pakistani retailer candidates); NFR-04 measurement used deterministic local fixtures (`product_jsonld.html`) with mocked `SafeFetcher`.
  - In-process `_in_flight_listings` deduplicates within a single Python process; cross-process deduplication relies on the DB `STARTED` check + `STALE_STARTED_TIMEOUT`.

### S-03 Final Concurrency Audit & Phase 01 Status (2026-11-27)

- **Deployment topology check (`architecture.md`, `ADR-001`–`ADR-005`, `plan.md`):**
  - Approved baseline is a modular logical architecture with a locally hosted backend for demonstration; no multi-worker WSGI/ASGI or multi-instance deployment topology is approved.
  - **Single-process concurrency:** Covered by `_in_flight_lock` + `_in_flight_listings` in `freshness.py`, active `STARTED` DB check, and `expire_abandoned_attempts()` (`STALE_STARTED_TIMEOUT = 30s`).
  - **Multiple Django worker processes / multiple application instances:** A narrow TOCTOU race exists between `SourceCheckAttempt(outcome=STARTED).exists()` and `SourceCheckAttempt.objects.create(outcome=STARTED)` across separate processes because `_in_flight_lock` is process-local. Cross-process protection is **not** required under the current single-host local demonstration baseline; if multi-worker/multi-instance deployment is approved later, the smallest consistent fix (with no Redis/Celery/new dependencies) is a PostgreSQL partial unique constraint on `SourceCheckAttempt(listing)` where `outcome='STARTED'` plus `IntegrityError` handling.
- **S-03 status:** `Under Review` (not `Accepted`).
- **Preserved verification evidence:** Freshness tests `22/22`, full backend regression `94/94`, NFR-04 fixture coverage `4/4 = 100.0%`, Android `testDebugUnitTest assembleDebug lintDebug --offline` `BUILD SUCCESSFUL`, `manage.py check` `0 issues`, `makemigrations --check --dry-run` `No changes detected`, `pip check` `No broken requirements found`.
- **AC-13.5:** Offline viewing of stored `last_updated_date` remains deferred to S-06 Room caching.
- **Phase 01 continuation:** All four Batch 01 slices (`S-01`, `S-02`, `S-03`, `S-04`) are `Under Review` awaiting human acceptance and Phase 01 integration; Batch 02 (`S-05` Favourite Management) is the next dependency-ready slice once Batch 01 is accepted / Batch 02 is authorized.

---

## S-05 Favourite Management — Implementation Evidence (2026-11-28)

- **Slice:** S-05 (Favourite Management — FR-09; Owner A, Batch 02)
- **Status:** `Under Review`
- **Backend files created:**
  - `backend/apps/wardrobe/serializers.py` — `FavouriteSerializer` (reusing `ListingSerializer`), `FavouriteCreateSerializer`
  - `backend/apps/wardrobe/views.py` — `FavouriteListCreateView` (`GET`/`POST /api/v1/favourites/`), `FavouriteDetailView` (`DELETE /api/v1/favourites/{id}/`)
  - `backend/apps/wardrobe/urls.py` — `wardrobe` URL namespace
  - `backend/apps/wardrobe/tests/test_favourites_api.py` — 6 API tests (guest 401 denial, authenticated create/list with `OUT_OF_STOCK` visibility, duplicate prevention, user isolation, safe removal + 404 retry, invalid/missing `listing_id` 400)
- **Backend files modified:**
  - `backend/config/urls.py` — mounted `apps.wardrobe.urls` under `/api/v1/`
- **Android files created:**
  - `android/app/src/main/java/com/clothingfinder/app/data/wardrobe/api/FavouriteDtos.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/wardrobe/api/FavouriteApi.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/wardrobe/FavouriteRepository.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/wardrobe/FavouritesViewModel.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/wardrobe/FavouritesScreen.kt`
  - `android/app/src/test/java/com/clothingfinder/app/FavouriteRepositoryTest.kt`
  - `android/app/src/test/java/com/clothingfinder/app/FavouritesViewModelTest.kt`
- **Android files modified:**
  - `android/app/src/main/java/com/clothingfinder/app/data/AppContainer.kt` — initialized `favourites: FavouriteDataSource`
  - `android/app/src/main/java/com/clothingfinder/app/ui/listings/ListingViewModels.kt` — shared reactive favourite state and guest/error handling in `ListingListViewModel` and `ListingDetailViewModel`
  - `android/app/src/main/java/com/clothingfinder/app/ui/listings/ListingScreens.kt` — Save/Saved action on `ListingCard` and `ListingDetailScreen`, Favourites button in top bar, inline error display
  - `android/app/src/main/java/com/clothingfinder/app/ui/navigation/AppNavigation.kt` — wired `"favourites"` route, passed `AppContainer.favourites`, cleared in-memory favourite cache on logout
- **Verification commands executed:**
  - `JWT_SIGNING_KEY=... backend/.venv/bin/python backend/manage.py test apps.wardrobe --noinput -v 2` → `Ran 6 tests in 43.850s — OK`
  - `JWT_SIGNING_KEY=... backend/.venv/bin/python backend/manage.py test apps --noinput -v 2` → `Ran 100 tests in 150.004s — OK`
  - `JWT_SIGNING_KEY=... backend/.venv/bin/python backend/manage.py check` → `System check identified no issues (0 silenced).`
  - `JWT_SIGNING_KEY=... backend/.venv/bin/python backend/manage.py makemigrations --check --dry-run` → `No changes detected`
  - `backend/.venv/bin/python -m pip check` → `No broken requirements found.`
  - `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" bash -c 'cd /Users/osamao/Desktop/clothing-finder/android && ./gradlew testDebugUnitTest assembleDebug lintDebug --offline'` → `BUILD SUCCESSFUL in 7m 6s`
- **Scope confirmation:** S-06 (offline access), S-07 (account deletion), and S-08 (favourite synchronization) remain untouched (`Not Started`).

---

## S-06 Offline Access & Logout Protection — Implementation Evidence (2026-11-28)

- **Slice:** S-06 (Offline Access & Logout Protection — FR-10, NFR-02; Owner C, Batch 02)
- **Status:** `Under Review`
- **Persistence architecture:**
  - Zero-dependency local SQLite persistence (`SqliteOfflineCacheStore` extending `android.database.sqlite.SQLiteOpenHelper` with `Gson` serialization in `clothing_finder_cache.db`) behind the `OfflineCacheStore` interface.
  - Tables `cached_listings` and `cached_favourites` keyed by `account_id` (`userId` from `EncryptedAuthSessionStore`), preserving richer `is_detail=1` fields (`description`, `lastUpdatedDate`) across list refreshes and upserting favourite listings so saved favourites remain openable offline.
- **Account isolation, logout, & reauthentication:**
  - `ListingRepository` and `FavouriteRepository` enforce `AuthSessionStore.load()?.userId` at the repository layer.
  - Guests / logged-out sessions cannot read account-associated cached favourites (`AuthenticationRequiredException`) or offline cached listings (`OfflineNoCacheException`).
  - Logout clears `AuthSessionStore` and in-memory `FavouriteRepository` state and pops the navigation back stack (`popUpTo(0)`), while SQLite rows remain keyed by `account_id` (not deleted on logout per AC-10.3) and are restored only when the matching `account_id` reauthenticates.
  - Offline favourite mutations (`addFavourite` / `removeFavourite`) throw `OfflineMutationUnsupportedException` (S-08 synchronization remains untouched).
- **Android files created:**
  - `android/app/src/main/java/com/clothingfinder/app/data/local/OfflineCacheStore.kt`
  - `android/app/src/test/java/com/clothingfinder/app/OfflineAccessTest.kt`
- **Android files modified:**
  - `android/app/src/main/java/com/clothingfinder/app/data/AppContainer.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/ListingRepository.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/wardrobe/FavouriteRepository.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/listings/ListingViewModels.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/listings/ListingScreens.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/wardrobe/FavouritesViewModel.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/wardrobe/FavouritesScreen.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/navigation/AppNavigation.kt`
- **Verification commands executed:**
  - `JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" bash -c 'cd /Users/osamao/Desktop/clothing-finder/android && ./gradlew testDebugUnitTest assembleDebug lintDebug --offline'` → `BUILD SUCCESSFUL in 5m 52s` (includes `OfflineAccessTest`, `FavouriteRepositoryTest`, `FavouritesViewModelTest`, `ListingViewModelTest`, `ListingRepositoryTest`, `Auth*`, `Search*`)
  - `JWT_SIGNING_KEY=... backend/.venv/bin/python backend/manage.py check` → `System check identified no issues (0 silenced).`
  - `JWT_SIGNING_KEY=... backend/.venv/bin/python backend/manage.py makemigrations --check --dry-run` → `No changes detected`
  - `backend/.venv/bin/python -m pip check` → `No broken requirements found.`
  - `JWT_SIGNING_KEY=... backend/.venv/bin/python backend/manage.py test apps --noinput -v 2` → pending completion check (`task-650`)
- **Scope confirmation:** S-07 (account deletion) and S-08 (favourite synchronization / offline mutation queues / conflict resolution) remain untouched (`Not Started`).


---

## S-07 Account Deletion — Implementation Evidence (2026-11-28)

- **Slice:** S-07 (Account Deletion — FR-16; Owner D, Batch 02)
- **Status:** `Under Review`
- **Backend implementation:**
  - Added `DeleteAccountView` (`DELETE /api/v1/auth/account/delete/`, `accounts-delete`) in `backend/apps/accounts/views.py` and `backend/apps/accounts/urls.py`, protected by `IsAuthenticated`.
  - Runs in `@transaction.atomic`: calls `revoke_user_refresh_tokens(user)` to blacklist all outstanding `OutstandingToken` records for the user, then calls `user.delete()` (cascading `Favourite`, `EmailActionToken`, and `GoogleIdentity` rows while leaving `AuthRequestAttempt` digest-only rows, unrelated users, and catalog `Listing` records untouched).
  - Does not claim backup or third-party data deletion.
- **Android implementation & cache protection:**
  - Added `@DELETE("api/v1/auth/account/delete/")` to `AuthApi`, `deleteAccount(): String` to `AuthDataSource` and `AuthRepository` (clearing `AuthSessionStore` only after backend confirmation so failed requests preserve session for retry), and `clearAccount(accountId)` to `OfflineCacheStore` / `SqliteOfflineCacheStore` (deleting `cached_listings` and `cached_favourites` rows for that `account_id` only).
  - Added two-step confirmation UI (`awaitingDeleteConfirmation`, `requestDeleteAccount`, `cancelDeleteAccount`, `confirmDeleteAccount`, `deletedUserId`, `DELETED_MESSAGE`) in `AccountViewModel` and `AccountScreen`, plus `onAccountDeleted` in `AppNavigation` to clear `AppContainer.favourites.clearSessionCache()`, call `AppContainer.offlineCache.clearAccount(deletedId)`, and pop the back stack (`popUpTo(0)`).
- **S-08 coordination boundary:**
  - `DeleteAccountView` deletion is authoritative: S-08 must discard pending sync operations when the backend rejects with 401/404 for a deleted user rather than recreating records.
  - `AuthRepository.deleteAccount()` returns the deleted `userId` and `AccountViewModel.deletedUserId` / `OfflineCacheStore.clearAccount(accountId)` expose the boundary where S-08 must purge any pending offline mutations for that `accountId`. No sync queue was built in S-07.
- **Files created:**
  - `backend/apps/accounts/tests/test_account_deletion.py` (7 tests)
  - `android/app/src/test/java/com/clothingfinder/app/AccountDeletionTest.kt` (7 tests)
- **Files modified:**
  - `backend/apps/accounts/views.py`, `backend/apps/accounts/urls.py`
  - `android/app/src/main/java/com/clothingfinder/app/data/auth/api/AuthApi.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/auth/AuthRepository.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/local/OfflineCacheStore.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/auth/AuthViewModels.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/auth/AuthScreens.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/navigation/AppNavigation.kt`
  - `android/app/src/test/java/com/clothingfinder/app/OfflineAccessTest.kt`, `android/app/src/test/java/com/clothingfinder/app/AuthViewModelTest.kt`
  - `plan.md`, `docs/workflow/evidence-log.md`, `docs/workflow/plan-history.md`
- **Verification commands executed:**
  - `python backend/manage.py check` → `System check identified no issues (0 silenced).`
  - `python backend/manage.py makemigrations --check --dry-run` → `No changes detected`
  - `python backend/manage.py test apps.accounts.tests.test_account_deletion --noinput -v 2` → `Ran 7 tests in 208.335s — OK`
  - `python backend/manage.py test apps --noinput -v 2` → `Ran 107 tests in 155.548s — OK`
  - `./gradlew -p android testDebugUnitTest assembleDebug lintDebug --offline` → `BUILD SUCCESSFUL in 1m 15s`
- **Scope confirmation:** S-08 (favourite synchronization / offline mutation queues / conflict resolution) remains untouched (`Not Started`).


---

## S-08 Favourite Synchronization — Implementation Evidence (2026-11-28)

- **Slice:** S-08 (Favourite Synchronization — FR-11; Owner B, Batch 02)
- **Status:** `Under Review`
- **Backend verification & test:**
  - Verified existing `FavouriteListCreateView` (`get_or_create` idempotent `POST` returning `201`/`200`) and `FavouriteDetailView` (`DELETE` returning `204`/`404`) enforce `IsAuthenticated` and user ownership.
  - Added `test_deleted_account_cannot_recreate_or_sync_favourites` in `backend/apps/wardrobe/tests/test_favourites_api.py` confirming `401` on `GET`/`POST`/`DELETE` after account deletion.
- **Android synchronization architecture:**
  - Upgraded `SqliteOfflineCacheStore` (`DB_VERSION = 2`) in `OfflineCacheStore.kt` with `pending_favourite_ops` (`PRIMARY KEY (account_id, listing_id)`, `op_type` `ADD`/`REMOVE`, `favourite_id`, `created_at_ms`, `retry_count`, `last_error`).
  - `PRIMARY KEY (account_id, listing_id)` enforces per-account isolation, prevents duplicate queued operations, and implements most-recent-user-action-wins (AC-11.8); removing an unsynced `local-` favourite cancels its pending `ADD`.
  - Updated `SqliteOfflineCacheStore.clearAccount(accountId)` (S-07 boundary) to also delete `pending_favourite_ops` for the deleted account.
  - Updated `FavouriteRepository` with `Mutex`-guarded `syncPending(manual)`, optimistic offline `addFavourite` / `removeFavourite`, `IOException` fallback queueing, `MAX_AUTO_RETRIES = 3`, `401` expiration handling (preserving pending ops for reauthentication), mid-sync logout/account-switch abortion, partial-failure handling, and server reconciliation (`applyPendingOps`).
  - Registered `ConnectivityManager.NetworkCallback` in `AppContainer.initialize(context)` to trigger `favourites.syncPending()` on reconnection, and wired `AppNavigation` `"login"` `onSignedIn` to trigger `syncPending()` after reauthentication.
  - Exposed `syncStatus: StateFlow<FavouriteSyncStatus>` and `retrySync()` in `FavouritesViewModel` and added `SyncStatusBanner` with a `"Retry sync"` button in `FavouritesScreen.kt` (AC-11.5, AC-11.6).
- **Files created:**
  - `android/app/src/test/java/com/clothingfinder/app/FavouriteSyncTest.kt` (9 unit tests covering offline add/remove, online sync, retry threshold & manual retry, duplicate/conflicting ops, remove-then-add, concurrent sync deduplication, reconciliation preserving newer local ops, 401 reauthentication, account switching, logout, S-07 deletion, restart persistence, and partial failures)
- **Files modified:**
  - `backend/apps/wardrobe/tests/test_favourites_api.py`
  - `android/app/src/main/java/com/clothingfinder/app/data/local/OfflineCacheStore.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/wardrobe/FavouriteRepository.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/AppContainer.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/wardrobe/FavouritesViewModel.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/wardrobe/FavouritesScreen.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/navigation/AppNavigation.kt`
  - `android/app/src/test/java/com/clothingfinder/app/OfflineAccessTest.kt`
  - `plan.md`, `docs/workflow/evidence-log.md`, `docs/workflow/plan-history.md`
- **Independent audit fix:**
  - Fixed a server-reconciliation race condition in `FavouriteRepository.kt` (`init`, `refreshWithSource()`, and `syncPending()`) so active session `userId` is re-verified and `applyPendingOps()` is re-applied after `api.favourites()` returns.
- **Verification commands executed:**
  - `python backend/manage.py check` → `System check identified no issues (0 silenced).`
  - `python backend/manage.py makemigrations --check --dry-run` → `No changes detected`
  - `python backend/manage.py test apps --noinput -v 2` → `Ran 108 tests — OK`
  - `./gradlew -p android testDebugUnitTest assembleDebug lintDebug --offline` → `BUILD SUCCESSFUL`
- **Outstanding device-level acceptance requirements:**
  - Physical-device / emulator verification (`connectedDebugAndroidTest`) for real `ConnectivityManager.NetworkCallback` transitions, SQLite `DB_VERSION = 2` upgrade across process restart, `SyncStatusBanner` / `Retry sync` UI, and cross-device conflict timing (PRD AC-11.8 / OQ-10) remains pending.
