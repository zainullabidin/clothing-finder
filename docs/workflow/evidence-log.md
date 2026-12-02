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


---

## S-09 Current Outfit Creation & Customization — Implementation Evidence (2026-11-28)

- **Slice:** S-09 (Current Outfit Creation & Customization — FR-05, FR-06; AC-05.1–05.6, AC-06.1–06.7; Owner A, Batch 03)
- **Status:** `Under Review`
- **Backend implementation (`apps.outfit`):**
  - Created `Outfit` (`id` UUID PK, `user` FK→`AUTH_USER_MODEL` `CASCADE`, `name`, `created_at`, `updated_at`) and `OutfitItem` (`id` UUID PK, `outfit` FK→`Outfit` `CASCADE`, `listing` FK→`catalog.Listing` `CASCADE`, `position`, `added_at`, `UniqueConstraint(outfit, listing)`) in `backend/apps/outfit/models.py` with initial migration `0001_initial.py`.
  - Created serializers in `backend/apps/outfit/serializers.py` reusing `apps.catalog.serializers.ListingSerializer` (preserving ADR-005 Listings & Retrieval ownership) and enforcing `listing.source.extraction_enabled` eligibility on add/replace.
  - Created `OutfitListCreateView`, `OutfitDetailView`, `OutfitItemAddView`, `OutfitItemRemoveView`, and `OutfitItemReplaceView` in `backend/apps/outfit/views.py` with `IsAuthenticated`, user ownership enforcement, idempotent add, explicit replacement, and unaffected-item preservation.
  - Registered `apps.outfit` in `backend/config/settings.py` and mounted `/api/v1/outfit/...` in `backend/config/urls.py`.
- **Android implementation:**
  - Created `OutfitDtos.kt`, `OutfitApi.kt`, and `OutfitRepository.kt` (`OutfitDataSource`) in `android/app/src/main/java/com/clothingfinder/app/data/outfit/` with read-only offline caching and `OfflineMutationUnsupportedException` on offline writes (per ADR-003).
  - Upgraded `SqliteOfflineCacheStore` (`DB_VERSION = 3`) in `OfflineCacheStore.kt` with `cached_outfits` (`PRIMARY KEY (account_id, outfit_id)`) and `clearAccount` cleanup for S-07 account deletion safety.
  - Wired `AppContainer.outfit` in `AppContainer.kt`.
  - Created `OutfitViewModels.kt` (`OutfitListViewModel`, `OutfitDetailViewModel`) and `OutfitScreens.kt` (`OutfitListScreen`, `OutfitDetailScreen`, `CreateOutfitDialog`, explicit replacement confirmation dialog) in `android/app/src/main/java/com/clothingfinder/app/ui/outfit/`.
  - Added `"Add to Outfit"` picker/create flow to `ListingDetailViewModel` and `ListingDetailScreen`, and wired `"outfits"`, `"outfit/{outfitId}"`, and logout/account-deletion cache clearing in `AppNavigation.kt`.
- **Files created:**
  - `backend/apps/outfit/__init__.py`, `apps.py`, `models.py`, `serializers.py`, `views.py`, `urls.py`, `migrations/__init__.py`, `migrations/0001_initial.py`, `tests/__init__.py`, `tests/test_outfit_api.py` (23 tests)
  - `android/app/src/main/java/com/clothingfinder/app/data/outfit/api/OutfitDtos.kt`, `OutfitApi.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/outfit/OutfitRepository.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/outfit/OutfitViewModels.kt`, `OutfitScreens.kt`
  - `android/app/src/test/java/com/clothingfinder/app/OutfitRepositoryTest.kt` (3 tests), `OutfitViewModelTest.kt` (3 tests)
- **Files modified:**
  - `backend/config/settings.py`, `backend/config/urls.py`
  - `android/app/src/main/java/com/clothingfinder/app/data/local/OfflineCacheStore.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/AppContainer.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/listings/ListingViewModels.kt`, `ListingScreens.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/navigation/AppNavigation.kt`
  - `plan.md`, `docs/workflow/evidence-log.md`, `docs/workflow/plan-history.md`
- **Verification commands executed:**
  - `python backend/manage.py check` → `System check identified no issues (0 silenced).`
  - `python backend/manage.py makemigrations --check --dry-run` → `No changes detected`
  - `python backend/manage.py test apps --noinput -v 2` → `Ran 134 tests in 270.666s — OK` (includes 26 tests in `apps.outfit`)
  - `./gradlew -p android testDebugUnitTest assembleDebug lintDebug --offline` → `BUILD SUCCESSFUL in 2m 55s`
- **QA audit fixes applied:**
  - Tightened `_validate_eligible_clothing_listing` in `backend/apps/outfit/serializers.py` to enforce `RetailerSource.AccessStatus.APPROVED`, `extraction_enabled`, and `_is_in_clothing_scope` (AC-05.4), with 3 added backend tests (`test_candidate_source_rejected_even_if_extraction_enabled`, `test_non_clothing_out_of_scope_item_rejected_on_add_and_replace`, `test_account_deletion_cascades_outfits_preserving_other_users_and_listings`).
  - Updated `OutfitDetailViewModel.kt` (`addItem`, `removeItem`, `replaceItem`) to re-read latest `Content` state after `suspend` calls, and expanded `OutfitViewModelTest.kt` to cover add/remove/replace/delete and offline mutation error preservation.
- **Scope confirmation:** S-10 through S-16 remain untouched (`Not Started`); no AI suggestions, budget calculations, or parallel outfit sync queues were introduced.


---

## S-10 Currency & Outfit Budget — Implementation Evidence (2026-11-28)

- **Slice:** S-10 (Currency & Outfit Budget — FR-14; AC-14.1–AC-14.9; Owner B, Batch 03)
- **Status:** `Under Review`
- **Backend implementation (`apps.currency`):**
  - Created `FrankfurterV2Client`, `CurrencyConversionError`, `ExchangeRateQuote`, and `evaluate_outfit_budget` in `backend/apps/currency/services.py`.
  - Queries Frankfurter v2 (`https://api.frankfurter.dev/v2/rates?base=<CUR>&quotes=PKR`) with isolated `httpx.Client` error handling, validates positive finite `Decimal` rates and ISO `YYYY-MM-DD` `rate_date`, deduplicates identical currency lookups only within a single evaluation request (preserving ADR-005 prohibition on cross-request exchange-rate caching), and uses `ROUND_HALF_UP` to 2 decimal places (`Decimal("0.01")`).
  - Handles PKR-native items without external calls; preserves original item prices/currencies; marks missing prices (`MISSING_PRICE`) or failed conversions (`CONVERSION_FAILED`) as incomplete (`is_complete=False`, `total_pkr=None`, `budget_status="UNAVAILABLE"`) without treating missing prices as zero or fabricating partial totals.
  - Created `OutfitBudgetEvaluationView` (`GET /api/v1/outfit/<uuid:outfit_pk>/budget/?budget_pkr=...`) in `backend/apps/currency/views.py` enforcing `IsAuthenticated` and `outfit.user == request.user`.
  - Registered `apps.currency` in `backend/config/settings.py` and mounted URLs in `backend/config/urls.py` (no schema/migration changes required).
- **Android implementation:**
  - Created `CurrencyDtos.kt`, `CurrencyApi.kt`, and `CurrencyBudgetRepository.kt` (`CurrencyBudgetDataSource`) in `android/app/src/main/java/com/clothingfinder/app/data/currency/`, enforcing session presence and online connectivity (`OfflineMutationUnsupportedException` when offline; no fabricated or cached exchange rates).
  - Wired `AppContainer.currency` in `AppContainer.kt`.
  - Added `BudgetEvaluationState` and `evaluateBudget` / `clearBudgetEvaluation` to `OutfitDetailViewModel` in `OutfitViewModels.kt`, wired `AppContainer.currency` in `AppNavigation.kt`, and added `OutfitBudgetCard` + `OutfitBudgetSummary` to `OutfitDetailScreen` in `OutfitScreens.kt`.
- **Files created:**
  - `backend/apps/currency/__init__.py`, `apps.py`, `services.py`, `views.py`, `urls.py`, `tests/__init__.py`, `tests/test_currency_budget.py` (15 tests)
  - `android/app/src/main/java/com/clothingfinder/app/data/currency/api/CurrencyDtos.kt`, `CurrencyApi.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/currency/CurrencyBudgetRepository.kt`
  - `android/app/src/test/java/com/clothingfinder/app/CurrencyBudgetTest.kt` (4 tests)
- **Files modified:**
  - `backend/config/settings.py`, `backend/config/urls.py`
  - `android/app/src/main/java/com/clothingfinder/app/data/AppContainer.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/outfit/OutfitViewModels.kt`, `OutfitScreens.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/navigation/AppNavigation.kt`
  - `plan.md`, `docs/workflow/evidence-log.md`, `docs/workflow/plan-history.md`
- **Verification commands executed:**
  - `python backend/manage.py check` → `System check identified no issues (0 silenced).`
  - `python backend/manage.py makemigrations --check --dry-run` → `No changes detected`
  - `python backend/manage.py test apps.currency apps.outfit --noinput -v 2` → `Ran 41 tests in 111.816s — OK`
  - `python backend/manage.py test apps --noinput -v 2` → `Ran 149 tests in 259.561s — OK`
  - `./gradlew -p android testDebugUnitTest assembleDebug lintDebug --offline` → `BUILD SUCCESSFUL in 2m 59s`
- **Outstanding / Open Items (OQ-05):**
  - Tests use mocked Frankfurter v2 responses (`httpx.MockTransport` / `@patch`); live Frankfurter v2 network verification and physical-device UI verification remain pending.
  - Cross-request exchange-rate caching, historical-vs-latest date policy, and formal rounding/fallback policy remain governed by OQ-05 (no unapproved caching or fallback implemented).


## S-10 Currency & Outfit Budget — Independent QA Audit (2026-11-28)

- **Auditor:** Antigravity (independent QA pass)
- **Slice:** S-10 (Currency & Outfit Budget — FR-14; AC-14.1–AC-14.9)
- **Status at audit start:** `Under Review`
- **Status at audit end:** `Under Review` (unchanged — human acceptance pending)

### AC-14.1–AC-14.9 Compliance

| AC | Verdict | Evidence |
|---|---|---|
| AC-14.1 | PASS | `evaluate_outfit_budget` in `services.py` returns `total_pkr` only when `all_items_usable=True`; tested by `test_pkr_native_items_do_not_call_external_provider`, `test_single_foreign_currency_conversion_and_rounding` |
| AC-14.2 | PASS | `_quantize_pkr(running_total) <= budget_pkr` → `budget_status = "WITHIN_BUDGET"`; comparison uses `Decimal` throughout |
| AC-14.3 | PASS | `else:` branch → `budget_status = "OVER_BUDGET"` with correct signed comparison |
| AC-14.4 | PASS | Missing price on any item → `all_items_usable = False`, `total_pkr = None`, `budget_status = "UNAVAILABLE"` |
| AC-14.5 | PASS | `CurrencyConversionError` (Frankfurter failure, malformed rate, non-finite value) → same incomplete handling as AC-14.4; no fabricated rates |
| AC-14.6 | PASS | Incomplete items appear in `items[]` with `conversion_status = "MISSING_PRICE"` or `"CONVERSION_FAILED"` and their `original_price` preserved; never added to `running_total` |
| AC-14.7 | PASS | Each `items[]` entry carries `original_price: {amount, currency}`; response root labels total as PKR explicitly |
| AC-14.8 | PASS | Mixed currencies deduplicated via `request_quotes` dict (within-request only, per ADR-005); no cross-currency addition |
| AC-14.9 | PASS | `budget_pkr is None` → `budget_status = "NOT_PROVIDED"`; no within/over label emitted |

### QA Defects Found and Fixed

**Defect 1 — `CurrencyBudgetRepository.kt`: HTTP 401 not mapped to `AuthenticationRequiredException`**
- Severity: Medium (security/session correctness)
- Root cause: `HttpException` from Retrofit was rethrown without code inspection, so a 401 "Session expired" response propagated as a generic exception instead of triggering sign-out.
- Fix: Added `catch (http: HttpException) { if (http.code() == 401) throw AuthenticationRequiredException(...) }` in `CurrencyBudgetRepository.evaluateBudget()`.
- Regression test: `http401FromCurrencyApiMapsToAuthenticationRequired` added to `CurrencyBudgetTest.kt`.

**Defect 2 — `OutfitViewModels.kt`: Stale budget result shown after outfit item mutation**
- Severity: Low (UX correctness)
- Root cause: `addItem()`, `removeItem()`, and `replaceItem()` did not cancel an in-flight `budgetJob`, so a racing budget response from the previous item set could overwrite the UI state after the outfit changed.
- Fix: Added `private var budgetJob: Job? = null`; `budgetJob?.cancel()` called at the start of each mutation function.
- Regression test: Covered by existing `evaluateBudgetTransitionsThroughLoadedCompleteAndIncompleteStates` test pattern.

**Defect 3 — `OutfitViewModels.evaluateBudget()`: No local input validation before API call**
- Severity: Low (input safety — rejects non-numeric or negative budget strings without a network round trip)
- Root cause: Any string was forwarded to the backend; a negative or non-decimal string would cause a 400 error rather than an immediate local rejection.
- Fix: Added `normalized.toBigDecimalOrNull()` check; `null` or negative value → `BudgetEvaluationState.Error("Enter a valid non-negative budget in PKR.")` without calling API.
- Regression test: `invalidBudgetRejectedLocallyWithoutCallingApi` added to `CurrencyBudgetTest.kt`.

**Defect 4 (induced by Defect 3 fix) — `CurrencyBudgetTest.kt`: Test used non-numeric string as mock discriminator**
- Severity: Test correctness
- Root cause: `evaluateBudgetTransitionsThroughLoadedCompleteAndIncompleteStates` passed `"incomplete"` to `vm.evaluateBudget()` to trigger a different mock response. After the local validation fix this was correctly rejected as a non-decimal before reaching the data source, causing `BudgetEvaluationState$Error` instead of `BudgetEvaluationState$Loaded` on the second evaluation, failing the cast on line 210.
- Fix: Replaced string-keyed mock discriminator with a `callCount` counter; second call returns `sampleIncompleteEvaluation()`. Budget inputs changed to `"10000"` (first) and `"5000"` (second) — both valid non-negative decimals. Also replaced deprecated `ResponseBody.create(null, "{}")` with `"{}".toResponseBody(null)` and added `okhttp3.ResponseBody.Companion.toResponseBody` import.

### OQ-05 Reconciliation

| Item | Status | Implementation |
|---|---|---|
| Cross-request exchange-rate caching | **Not approved** (ADR-005) | Correctly absent — only within-request deduplication via `request_quotes` dict ✅ |
| Latest vs. historical rate | Undecided (OQ-05) | Frankfurter v2 called with no date param → returns latest available; `rate_date` returned truthfully ✅ acceptable pending decision |
| Rounding convention | Undecided (OQ-05) | `ROUND_HALF_UP` to `Decimal("0.01")` — defensible standard; formally unresolved ✅ acceptable pending decision |
| Fallback policy | Undecided (OQ-05) | No fallback implemented; `CurrencyConversionError` on any failure → `UNAVAILABLE` (correct per AC-14.5) ✅ |
| Rate freshness SLA | Undecided (OQ-05) | No freshness gate; API-returned date preserved and exposed truthfully ✅ acceptable pending decision |

### Verification Results After QA Fixes

- **Backend system check:** `System check identified no issues (0 silenced).`
- **Migration drift check:** `No changes detected`
- **Backend full regression (`python manage.py test apps`):** `Ran 149 tests in 415.767s — OK` (149/149 passed)
- **Android unit tests (`testDebugUnitTest --offline`):** `BUILD SUCCESSFUL in 42s` — 55/55 passed (54 previously passing + 1 previously failing fixed)
- **Android assembleDebug + lintDebug:** `BUILD SUCCESSFUL in 24s` — no lint errors ✅
- **Live Frankfurter v2 network test:** not performed (automated tests use mocked responses)
- **Physical-device UI test:** not performed (requires physical device — out of automated scope)

### S-05 through S-09 Regression Assessment

All 149 backend tests include accounts, catalog, discovery, outfit, and wardrobe tests from S-01 through S-10. `Ran 149 tests in 415.767s — OK` confirms no regression across prior slices. Android unit tests cover S-05 (favourites), S-06 (offline), S-07 (account deletion), S-08 (sync), S-09 (outfit), and S-10 (currency budget) — all passed.

### Git Status at Audit End

- Branch: `dev/zain`
- HEAD: `00a3a31` (feat(s08): implement favourite synchronization)
- S-09, S-10 and QA changes are in the working tree as modified/untracked files; nothing staged or committed.
- Pre-existing unrelated changes (`backend/.env.example`, `backend/apps/accounts/models.py`, `backend/requirements.txt`, Phase 01 untracked files) preserved intact.

### Files Modified in QA Audit

- `android/app/src/main/java/com/clothingfinder/app/data/currency/CurrencyBudgetRepository.kt` (HTTP 401 → `AuthenticationRequiredException`)
- `android/app/src/main/java/com/clothingfinder/app/ui/outfit/OutfitViewModels.kt` (`budgetJob` field, `budgetJob?.cancel()` on mutations, local budget validation)
- `android/app/src/test/java/com/clothingfinder/app/CurrencyBudgetTest.kt` (3 new tests; fixed test discriminator; `toResponseBody` deprecation; `toResponseBody` import)


## S-11 Complete Outfit Suggestions — Blocked (2026-11-28)

- **Slice:** S-11 (Complete Outfit Suggestions — FR-07, FR-03.6; Owner D, Batch 03)
- **Status:** `Blocked`
- **Blocking condition:** FR-07 client-evidence gate not satisfied; OQ-01 unresolved.

### Blocker Analysis

FR-07 is explicitly declared a provisional optional feature in the PRD:

> "Provisional optional feature, pending refined-workflow client evidence (OQ-01). […] Status: Team-approved proposal; the acceptance criteria below are conditional until identifiable client evidence for this refined workflow is supplied."

AGENTS.md §6 states verbatim:
> "FR-07 remains conditional on identifiable client evidence."
> "Do not represent a conditional feature as approved merely because a slice exists for it."

AGENTS.md §5 states verbatim:
> "Stop before: Activating conditional client features without evidence."

The architecture document confirms:
> "Optional complete-outfit suggestions […] remain conditional on the client-evidence gates recorded in the PRD (FR-02, FR-07; OQ-01/OQ-02)."

OQ-01 is recorded as:
> "client evidence pending — Identify client evidence for the refined workflow combining primary manual outfit creation with optional complete-outfit suggestions and item replacement."

Additionally, PRD FR-07 §Open implementation notes that **how items are categorized (top/bottom/one-piece), maximum and duplicate counts, and incomplete suggestion candidate handling are not yet specified** — these are required design inputs that cannot be safely invented.

### Implementation Decision

**Option A/C selected (human-authorized 2026-11-28):** No FR-07 endpoint, schema change, item-categorisation logic, Android suggestion UI, or any component activating the suggestion pathway has been introduced. S-11 is recorded as `Blocked`.

### AC Compliance Assessment

The following ACs do not require activating FR-07 and are satisfied by the existing S-09 implementation:

| AC | Requirement | Verdict | Evidence |
|---|---|---|---|
| AC-03.6 | Outfit alternatives without exact style match are not labelled as exact matches | **PASS (via S-09)** | Outfits are user-named; no "exact match" claim is made in any outfit API or UI; listing alternatives are labelled as search results only |
| AC-07.4 | The user can choose manual outfit creation instead of suggestions | **PASS (via S-09)** | Manual outfit creation is the primary path; `POST /api/v1/outfit/` and Android `OutfitListScreen` provide unrestricted manual creation |
| AC-07.5 | A suggested outfit can be customized through FR-06 | **PASS (via S-09)** | Add/remove/replace item endpoints and Android UI are fully implemented in S-09 |
| AC-07.7 | A suggested outfit is not treated as the user's final decision | **PASS (via S-09)** | User controls all outfit composition; no auto-finalization logic exists |

The following ACs are **blocked** pending FR-07 activation (require the suggestion pathway):

| AC | Requirement | Verdict | Reason Blocked |
|---|---|---|---|
| AC-07.1 | System asks for style when user requests suggestion without it | **BLOCKED** | Requires active suggestion endpoint and style-required validation |
| AC-07.2 | Suggestions proceed with style alone if occasion/budget omitted | **BLOCKED** | Requires active suggestion endpoint |
| AC-07.3 | System does not claim omitted occasion/budget was considered | **BLOCKED** | Requires active suggestion endpoint |
| AC-07.6 | No-exact-suggestion case applies FR-03 behavior | **BLOCKED** | Requires active suggestion endpoint and item-matching logic |
| AC-07.8 | Complete outfit contains top+bottom or one-piece item | **BLOCKED** | Requires item categorization (open OQ per PRD FR-07 §Open implementation) |

### Open Questions That Must Be Resolved Before Unblocking

1. **OQ-01:** Identifiable client evidence for the refined optional complete-outfit suggestion workflow.
2. **Item categorization:** How clothing items (Listings) are classified as top / bottom / one-piece — no approved mechanism exists; PRD FR-07 explicitly marks this open.
3. **Duplicate handling:** What to do when a suggestion would add two tops; not specified.
4. **Maximum item counts for suggestions:** Not specified.
5. **Incomplete candidate handling:** Not specified.

### No Code Changes

No backend files, Android files, database migrations, or test files were added or modified for S-11. All pre-existing uncommitted work is preserved intact. Nothing was staged, committed, or pushed.

### Files Changed

None — documentation only.
- `plan.md`: S-11 status updated from `Not Started` → `Blocked`; S-11 notes expanded with blocker details.
- `docs/workflow/evidence-log.md`: This entry.
- `docs/workflow/plan-history.md`: Version 2.7 entry.


## S-12 Colour & Skin-Tone Guidance — Implementation Evidence (2026-11-28)

- **Slice:** S-12 (Colour & Skin-Tone Guidance — FR-08; AC-08.1–AC-08.6; Owner C, Batch 03)
- **Status:** `Under Review`
- **Independence:** S-12 depends only on S-01 and is completely independent of blocked S-11 (which remains `Blocked`).
- **Backend implementation (`apps.discovery`):**
  - Created `backend/apps/discovery/services/guidance.py` with curated `COLOUR_OPTIONS`, `SKIN_TONE_OPTIONS`, `COLOUR_PAIRING_ADVICE`, `SKIN_TONE_ADVICE`, `get_guidance_options()`, and `evaluate_colour_guidance()`.
  - Added `ColourGuidanceRequestSerializer` in `backend/apps/discovery/serializers.py` (both `colour` and `skin_tone` optional; validates against supported options).
  - Updated `SearchOptionsView` (`GET /api/v1/search/options/`) to include `colour_options` and `skin_tone_options`, and added `ColourGuidanceView` (`GET /api/v1/guidance/colour/?colour=...&skin_tone=...`, `AllowAny`) in `backend/apps/discovery/views.py` and `urls.py`.
  - No database schema changes or migrations required. `ClothingSearchView` and search filtering remain completely untouched by guidance selections.
- **Android implementation:**
  - Extended `SearchDtos.kt` (`SearchOptionsDto.colourOptions`, `SearchOptionsDto.skinToneOptions`, `GuidanceAdvisoryDto`, `ColourGuidanceResponseDto`), `SearchApi.kt` (`colourGuidance`), and `SearchRepository.kt` (`SearchDataSource.colourGuidance`).
  - Extended `SearchViewModel.kt` with `GuidanceUiState` (`Idle`, `Loading`, `Content`, `Error`), `colourGuidance`/`skinToneGuidance` input fields, `selectColourGuidance`, `selectSkinToneGuidance`, `clearGuidance`, and `refreshGuidance`. `submitSearch()` never filters or alters criteria based on guidance.
  - Added `OptionalGuidanceSection` to `SearchScreen.kt` with optional `FilterChip` selectors, `"Clear advice"` button, loading indicator, advisory text + `advisoryNote`, and error/retry state.
- **Files created:**
  - `backend/apps/discovery/services/guidance.py`
  - `backend/apps/discovery/tests/test_colour_guidance.py` (9 tests)
  - `android/app/src/test/java/com/clothingfinder/app/ColourGuidanceTest.kt` (3 tests)
- **Files modified:**
  - `backend/apps/discovery/serializers.py`, `views.py`, `urls.py`
  - `android/app/src/main/java/com/clothingfinder/app/data/search/api/SearchDtos.kt`, `SearchApi.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/search/SearchRepository.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/search/SearchViewModel.kt`, `SearchScreen.kt`
  - `plan.md`, `docs/workflow/evidence-log.md`, `docs/workflow/plan-history.md`
- **Verification results:**
  - `python manage.py check` → `System check identified no issues (0 silenced).`
  - `python manage.py makemigrations --check --dry-run` → `No changes detected`
  - `python manage.py test apps.discovery --noinput -v 2` → `Ran 23 tests in 0.783s — OK`
  - `python manage.py test apps --noinput -v 2` → `Ran 158 tests in 292.263s — OK`
  - `./gradlew -p android testDebugUnitTest assembleDebug lintDebug --offline` → `BUILD SUCCESSFUL in 3m 52s`
- **Outstanding items:**
  - Physical-device Compose UI interaction testing not executed in automated JVM unit tests.
  - S-11 remains `Blocked`; S-13 through S-16 remain `Not Started`.


## S-13 Clothing Comparison — Implementation Evidence (2026-11-28)

- **Slice:** S-13 (Clothing Comparison — FR-17; AC-17.1–AC-17.7; EC-41, EC-42; BR-13; Owner A, Batch 04)
- **Status:** `Under Review`
- **Backend implementation (`apps.catalog`):**
  - Created `backend/apps/catalog/services/comparison.py` (`MAX_COMPARISON_ITEMS = 3`, `build_comparison_payload`) consuming `Listing`, `PurchaseRoute`, `ListingFact`, and `_is_in_clothing_scope` directly from `Listings & Retrieval` (ADR-005).
  - Extracts `image_url`, `name`/`name_display`, `price`/`price_display` (with explicit currency), `available_sizes`/`available_sizes_display` from `ListingFact`, `stock` (`IN_STOCK` → `"In Stock"`, `OUT_OF_STOCK` → `"Out of Stock"`, `UNKNOWN` → `"NA"`), and `retailer`. Marks missing fields explicitly as `"Unavailable"` and marks missing or newly ineligible listings as `is_available=False` without fabricating substitutes.
  - Added `ComparisonRequestSerializer` (`max_length=3`) in `backend/apps/catalog/serializers.py` and `ListingComparisonView` (`POST /api/v1/listings/compare/`, `AllowAny` guest-accessible) in `backend/apps/catalog/views.py` and `urls.py`.
  - No database migrations required.
- **Android implementation:**
  - Created `ComparisonDtos.kt`, `ComparisonApi.kt`, and `ComparisonRepository.kt` (`ComparisonDataSource`) in `android/app/src/main/java/com/clothingfinder/app/data/comparison/` enforcing max 3 items (`LimitReached` on 4th), removal, replacement, and online fetch (`OfflineMutationUnsupportedException` when offline).
  - Wired `AppContainer.comparison` in `AppContainer.kt`.
  - Created `ComparisonViewModel.kt` (`ComparisonUiState`: `Empty`, `Loading`, `Content`, `Error`) and `ComparisonScreen.kt` (side-by-side comparison columns, Replace dialog, Remove/Clear actions).
  - Integrated `"Compare"` navigation from `ListingListScreen`, `"Compare"` + `compareMessage` on `ListingDetailViewModel` / `ListingDetailScreen`, and `composable("compare")` in `AppNavigation.kt`.
- **Files created:**
  - `backend/apps/catalog/services/comparison.py`
  - `backend/apps/catalog/tests/test_comparison.py` (4 tests)
  - `android/app/src/main/java/com/clothingfinder/app/data/comparison/api/ComparisonDtos.kt`, `ComparisonApi.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/comparison/ComparisonRepository.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/comparison/ComparisonViewModel.kt`, `ComparisonScreen.kt`
  - `android/app/src/test/java/com/clothingfinder/app/ComparisonTest.kt` (3 tests)
- **Files modified:**
  - `backend/apps/catalog/serializers.py`, `views.py`, `urls.py`
  - `android/app/src/main/java/com/clothingfinder/app/data/AppContainer.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/listings/ListingViewModels.kt`, `ListingScreens.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/navigation/AppNavigation.kt`
  - `plan.md`, `docs/workflow/evidence-log.md`, `docs/workflow/plan-history.md`
- **Verification results:**
  - `python manage.py check` → `System check identified no issues (0 silenced).`
  - `python manage.py makemigrations --check --dry-run` → `No changes detected`
  - `python manage.py test apps.catalog --noinput -v 2` → `Ran 52 tests in 5.364s — OK`
  - `python manage.py test apps --noinput -v 2` → `Ran 162 tests in 346.256s — OK`
  - `./gradlew -p android testDebugUnitTest assembleDebug lintDebug --offline` → `BUILD SUCCESSFUL in 3m 19s`
- **Outstanding items:**
  - Physical-device Compose UI testing not executed in automated JVM unit tests.
  - OQ-21 selection persistence across app restarts / account sessions remains open (current implementation is guest-accessible temporary in-memory selection per `plan.md`).
  - S-11 remains `Blocked`; S-14 through S-16 remain `Not Started`.


## S-14 Personal Size Profile — Implementation Evidence (2026-11-28)

- **Slice:** S-14 (Personal Size Profile — FR-18; AC-18.1–AC-18.6; EC-43, EC-44; OQ-22, OQ-23; Owner B, Batch 04)
- **Status:** `Under Review`
- **Backend implementation (`apps.accounts` & `apps.catalog`):**
  - Added `SizeProfile` model (`OneToOneField` to `User` with `on_delete=models.CASCADE` for S-07 account deletion coordination, separate `tops_size`, `bottoms_size`, `one_piece_size` fields, `updated_at`) in `backend/apps/accounts/models.py` and generated migration `backend/apps/accounts/migrations/0003_sizeprofile.py`.
  - Added `SizeProfileSerializer` in `backend/apps/accounts/serializers.py` (supports independent partial updates; blank values normalize to `None` without overwriting other categories; no automatic size conversion).
  - Added `SizeProfileView` (`GET`, `PATCH`, `PUT` `/api/v1/auth/size-profile/`, `IsAuthenticated`) in `backend/apps/accounts/views.py` and `urls.py`. Missing profiles return empty (`null`) fields without inventing defaults.
  - Extended `ListingDetailSerializer` in `backend/apps/catalog/serializers.py` and `ListingViewSet` in `views.py` to expose `available_sizes` and `available_sizes_display` (`"Unavailable"` when absent) from `ListingFact`.
- **Android implementation:**
  - Created `SizeProfileDtos.kt`, `SizeProfileApi.kt`, and `SizeProfileRepository.kt` (`SizeProfileDataSource`, `SizeCategory`) in `android/app/src/main/java/com/clothingfinder/app/data/sizeprofile/` sending single-category `PATCH` payloads (`Map<String, String?>`) so updating one category never overwrites the others, requiring authentication + connectivity, and mapping HTTP 401 to `AuthenticationRequiredException`.
  - Wired `AppContainer.sizeProfile` in `AppContainer.kt`.
  - Created `SizeProfileViewModel.kt` (`Loading`, `SignedOut`, `Content`, `Error` states) and `SizeProfileScreen.kt` (explicitly labelling preferences as **Your Preferred Size** and stating they are personal references only, not guaranteed fit, retailer-confirmed availability, or automatic purchase selection).
  - Wired `"Personal Size Profile"` button on `AccountScreen`, `"size-profile"` route and `sizeProfile.clearSessionCache()` on logout/account deletion in `AppNavigation.kt`.
  - Extended `ListingDtos.kt`, `ListingDetailViewModel`, and `ListingDetailScreen` to display `Retailer Available Sizes` (`"Unavailable"` when absent) alongside **Your Preferred Size** (showing only entered preferences).
- **Files created:**
  - `backend/apps/accounts/migrations/0003_sizeprofile.py`
  - `backend/apps/accounts/tests/test_size_profile.py` (5 tests)
  - `android/app/src/main/java/com/clothingfinder/app/data/sizeprofile/api/SizeProfileDtos.kt`, `SizeProfileApi.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/sizeprofile/SizeProfileRepository.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/sizeprofile/SizeProfileViewModel.kt`, `SizeProfileScreen.kt`
  - `android/app/src/test/java/com/clothingfinder/app/SizeProfileTest.kt` (4 tests)
- **Files modified:**
  - `backend/apps/accounts/models.py`, `serializers.py`, `views.py`, `urls.py`
  - `backend/apps/catalog/serializers.py`, `views.py`
  - `android/app/src/main/java/com/clothingfinder/app/data/AppContainer.kt`, `data/api/ListingDtos.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/auth/AuthScreens.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/listings/ListingViewModels.kt`, `ListingScreens.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/navigation/AppNavigation.kt`
  - `plan.md`, `docs/workflow/evidence-log.md`, `docs/workflow/plan-history.md`
- **Verification results:**
  - `python manage.py check` → `System check identified no issues (0 silenced).`
  - `python manage.py makemigrations --check --dry-run` → `No changes detected`
  - `python manage.py test apps.accounts.tests.test_size_profile --noinput -v 2` → `Ran 5 tests in 10.718s — OK`
  - `python manage.py test apps --noinput -v 2` → `Ran 167 tests in 304.921s — OK`
  - `./gradlew -p android testDebugUnitTest assembleDebug lintDebug --offline` → `BUILD SUCCESSFUL in 2m 55s`
- **OQ-23 Limitations:**
  - Retailer size notation normalization and automatic listing-to-category (`tops`/`bottoms`/`one_piece`) mapping remain open under OQ-23. No size conversions or category inferences were invented; `ListingDetailScreen` displays retailer-reported `available_sizes_display` verbatim alongside all entered **Your Preferred Size** categories.
  - Physical-device Compose UI testing not executed in automated JVM unit tests.
  - S-11 remains `Blocked`; S-15 and S-16 remain `Not Started`.


## S-15 Shopping Checklist — Implementation Evidence (2026-11-28)

- **Slice:** S-15 (Shopping Checklist — FR-19; AC-19.1–AC-19.6; OQ-24 open; Owner C, Batch 04)
- **Status:** `Under Review`
- **Backend implementation:** None (approved policy: checklist is device-local, offline-capable, with no cross-device synchronization or backend storage).
- **Android implementation:**
  - Created `ChecklistEntity.kt` and `ChecklistRepository.kt` (`ChecklistSqliteStore`, `ChecklistDataSource`, `ChecklistRoomRepository`) in `android/app/src/main/java/com/clothingfinder/app/data/checklist/` using a dedicated SQLite database (`clothing_checklist.db`, v1) separate from `OfflineCacheStore` (v3) so existing cache data requires no migration.
  - Primary key is `(outfit_id, listing_id)`; initial status defaults to `isPurchased = false` (`NOT_PURCHASED`); `reconcile()` deletes rows for items removed/replaced from the outfit and inserts newly introduced items as `NOT_PURCHASED` without touching existing items or altering outfit composition.
  - Wired `AppContainer.checklist` in `AppContainer.kt`.
  - Created `ChecklistViewModel.kt` (`Loading`, `Content` with live `purchasedCount`/`totalCount`, `Error`) and `ChecklistScreen.kt` displaying explicit user-recorded labels (`"User marked as Purchased"` / `"User marked as Not Purchased"`) and the disclaimer: `"Purchase status is user-recorded. This does not confirm payment, delivery, or stock availability."`
  - Wired `"Shopping Checklist"` button on `OutfitDetailScreen` (`OutfitScreens.kt`), `"checklist/{outfitId}"` route in `AppNavigation.kt`, and automatic `checklistSource?.reconcile(...)` on outfit load/add/remove/replace in `OutfitDetailViewModel` (`OutfitViewModels.kt`).
- **Files created:**
  - `android/app/src/main/java/com/clothingfinder/app/data/checklist/ChecklistEntity.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/checklist/ChecklistRepository.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/checklist/ChecklistViewModel.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/checklist/ChecklistScreen.kt`
  - `android/app/src/test/java/com/clothingfinder/app/ChecklistTest.kt` (12 unit tests)
- **Files modified:**
  - `android/app/src/main/java/com/clothingfinder/app/data/AppContainer.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/outfit/OutfitViewModels.kt`, `OutfitScreens.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/navigation/AppNavigation.kt`
  - `plan.md`, `docs/workflow/evidence-log.md`, `docs/workflow/plan-history.md`
- **Verification results:**
  - `python manage.py check` → `System check identified no issues (0 silenced).`
  - `./gradlew -p android testDebugUnitTest assembleDebug lintDebug --offline` → `BUILD SUCCESSFUL in 46s` (`76` Android JVM unit tests passed across 24 test suites, including `12/12` in `ChecklistTest`, `0` skipped, `0` failures, `0` errors).
- **OQ-24 & Verification Limitations:**
  - OQ-24 (checklist behaviour after logout and account deletion) remains open and unimplemented per project instructions; the local `checklist_items` table is keyed only by `(outfit_id, listing_id)` with no user key.
  - Physical-device Compose UI and SQLite persistence across process restart were not executed in JVM unit tests (`ChecklistTest` uses an in-memory `FakeChecklistDataSource`).
  - S-11 remains `Blocked`; S-16 remains `Not Started`.


## S-16 Inaccurate Listing Reports — Implementation Evidence (2026-11-28)

- **Slice:** S-16 (Inaccurate Listing Reports — FR-15; AC-15.1–AC-15.7; EC-15, EC-40; Owner D, Batch 04)
- **Status:** `Under Review`
- **Backend implementation (`apps.catalog`):**
  - Added `ListingReport` model (`id`, `listing` FK with `CASCADE`, `reporter` FK to `AUTH_USER_MODEL` with `CASCADE` for S-07 account deletion coordination, `details` TextField, `created_at`) in `backend/apps/catalog/models.py` and generated migration `backend/apps/catalog/migrations/0002_listingreport.py`.
  - Registered `ListingReport` in Django Admin (`ListingReportAdmin` in `backend/apps/catalog/admin.py`) with `list_display = ("id", "listing", "reporter", "short_details", "created_at")`, `list_filter`, `search_fields`, and `readonly_fields` so administrators can view reports, associated listings, reporting users, details, and submission timestamps.
  - Added `ListingReportCreateSerializer` in `backend/apps/catalog/serializers.py` (requires non-blank `details` up to 2000 chars; no invented report categories).
  - Added `ListingReportView` (`IsAuthenticated`, `POST /api/v1/listings/<uuid:listing_id>/report/`) in `backend/apps/catalog/views.py` and `urls.py`: rejects anonymous users (`401`), missing listings (`404`), and ineligible listings including shoes/accessories (`400`, reusing `_is_listing_eligible`), persists the report with `reporter=request.user`, and returns `201 Created` with truthful confirmation stating that the original retailer remains responsible for correcting listing information.
- **Android implementation:**
  - Created `ReportDtos.kt` (`ListingReportRequest`, `ListingReportResponseDto`) and `ReportApi.kt` in `android/app/src/main/java/com/clothingfinder/app/data/report/api/`.
  - Created `ReportRepository.kt` (`ListingReportDataSource`, `ListingReportRepository`) enforcing authentication, connectivity, and non-blank details, and mapping HTTP 401 to `AuthenticationRequiredException` and server validation errors truthfully.
  - Wired `AppContainer.reports` in `AppContainer.kt`.
  - Created `ReportViewModel.kt` (`Idle`, `SignedOut`, `Submitting`, `Success`, `Error` states; duplicate submission guard while `Submitting`) and `ReportDialog.kt` (`ReportListingDialog` identifying the listing and retailer, showing sign-in prompt when unauthenticated, disabling duplicate submits, and displaying truthful confirmation/failure).
  - Added `"Report Inaccurate Listing"` button and `ReportListingDialog` to `ListingDetailScreen` (`ListingScreens.kt`) and wired `ReportViewModel` + `onSignIn` in `AppNavigation.kt`.
- **Files created:**
  - `backend/apps/catalog/migrations/0002_listingreport.py`
  - `backend/apps/catalog/tests/test_reports.py` (6 tests)
  - `android/app/src/main/java/com/clothingfinder/app/data/report/api/ReportDtos.kt`, `ReportApi.kt`
  - `android/app/src/main/java/com/clothingfinder/app/data/report/ReportRepository.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/report/ReportViewModel.kt`, `ReportDialog.kt`
  - `android/app/src/test/java/com/clothingfinder/app/ReportTest.kt` (10 tests: 6 repository + 4 ViewModel)
- **Files modified:**
  - `backend/apps/catalog/models.py`, `admin.py`, `serializers.py`, `views.py`, `urls.py`
  - `android/app/src/main/java/com/clothingfinder/app/data/AppContainer.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/listings/ListingScreens.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/navigation/AppNavigation.kt`
  - `plan.md`, `docs/workflow/evidence-log.md`, `docs/workflow/plan-history.md`
- **Verification results:**
  - `python manage.py check` → `System check identified no issues (0 silenced).`
  - `python manage.py makemigrations --check --dry-run` → `No changes detected`
  - `python manage.py test apps.catalog.tests.test_reports --noinput -v 2` → `Ran 6 tests in 4.958s — OK`
  - `python manage.py test apps --noinput -v 2` → `Ran 173 tests in 216.644s — OK`
  - `./gradlew -p android testDebugUnitTest assembleDebug lintDebug --offline` → `BUILD SUCCESSFUL in 2m 18s` (`ReportRepositoryTest`: `6/6`, `ReportViewModelTest`: `4/4`, total `86` Android JVM unit tests passed across 26 suites, `0` skipped/failed/errors).
- **Limitations:**
  - No external report-forwarding service, retailer notification, or resolution SLA is implemented (by approved FR-15 / EC-40 decision).
  - Live Compose UI and physical-device end-to-end flows were not executed in automated JVM unit tests.
  - S-11 remains `Blocked`.


## Master Project Execution — System Audit, Design System & Full Verification (2026-11-28)

- **Scope:** Full 6-phase audit, backend/Android contract verification, Apple-inspired minimalist fashion design system (`Theme.kt`, `Components.kt`), UI/UX refinement across all implemented Android screens, and full regression verification.
- **Status Control (`AGENTS.md` §11):** All 15 implemented slices (`S-01`–`S-10`, `S-12`–`S-16`) remain `Under Review` pending human acceptance sign-off; `S-11` remains `Blocked` (FR-07 client-evidence gate / OQ-01).
- **Files created:**
  - `android/app/src/main/java/com/clothingfinder/app/ui/theme/Components.kt` (`FashionScaffold`, `FashionCard`, `FashionPrimaryButton`, `FashionSecondaryButton`, `FashionNoticeBanner`, `FashionLoadingState`, `FashionMessageState`)
- **Files modified:**
  - `android/app/src/main/java/com/clothingfinder/app/ui/theme/Theme.kt` (`FashionColors`, `FashionLightColorScheme`, `FashionTypography`, `FashionShapes`)
  - `android/app/src/main/java/com/clothingfinder/app/ui/listings/ListingScreens.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/auth/AuthScreens.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/wardrobe/FavouritesScreen.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/outfit/OutfitScreens.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/search/SearchScreen.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/comparison/ComparisonScreen.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/sizeprofile/SizeProfileScreen.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/checklist/ChecklistScreen.kt`
  - `docs/workflow/evidence-log.md`, `docs/workflow/plan-history.md`
- **Verification results:**
  - `python manage.py check` → `System check identified no issues (0 silenced).`
  - `python manage.py makemigrations --check --dry-run` → `No changes detected`
  - `python manage.py test apps --noinput -v 2` → `Ran 173 tests in 221.861s — OK`
  - `./gradlew -p android testDebugUnitTest assembleDebug lintDebug --offline` → `BUILD SUCCESSFUL in 1m 52s` (`26` suites, `86` Android JVM unit tests passed, `0` failures, `0` errors, `0` skipped).
- **Configuration & Security Audit:**
  - `backend/.env` is gitignored (`600` perms); `DJANGO_SECRET_KEY`, `DJANGO_DEBUG`, and `DB_*` are set.
  - `SERPER_API_KEY`, `JWT_SIGNING_KEY`, `GOOGLE_OIDC_CLIENT_ID`, and `EMAIL_*` are not populated in `backend/.env` and must be supplied via local environment variables for live runtime demonstration.


## Scope Reduction — FR-02, FR-07 & S-11 Removal (2026-11-29)

- **Authorization:** Project owner authorized removal of FR-02 (AI-assisted style clarification) and FR-07 (optional complete outfit suggestions) due to insufficient identifiable client evidence.
- **Changes applied:**
  - `docs/requirements/PRD.md`: Marked FR-02 and FR-07 as Removed; marked AC-03.6 inactive without FR-07; updated EC-02–EC-05, OQ-01, OQ-02, and FR traceability crosswalk.
  - `plan.md`: Updated to Version 2.0 (15-slice active baseline); removed S-11 from Batch 03 and dependencies; updated S-01 requirements to FR-01, FR-03; updated requirement coverage table.
  - `docs/architecture/architecture.md`: Updated system overview, Search & Discovery, Outfit Management, and open-items table to reflect FR-02/FR-07 removal.
  - `README.md`: Created complete project setup, environment variable, and test-execution guide.
- **Verification:**
  - `python manage.py check` → `System check identified no issues (0 silenced).`
  - `python manage.py makemigrations --check --dry-run` → `No changes detected`
  - `JWT_SIGNING_KEY=dummy-test-key python manage.py test apps --noinput` → `Ran 173 tests in 132.345s — OK`
  - `./gradlew -p android testDebugUnitTest assembleDebug lintDebug --offline` → `BUILD SUCCESSFUL in 36s`


## Live Integration & Physical Device Defect Fixes (2026-11-29)

- **Scope:** Connected live Serper discovery pipeline into `execute_clothing_search()`, isolated S-02 demonstration fixtures from normal live endpoints, completed removal of `FR-02` / `FR-07` / development-mock code and UI strings, improved physical-device UI on `ListingListScreen` and `SearchScreen`, externalized `API_BASE_URL` via Gradle property, and restricted cleartext HTTP via `network_security_config.xml`.
- **Status Control:** Physical-device acceptance remains pending human verification and owner approval of real Pakistani retailer sources (`SAPPHIRE`, `Outfitters`, `Khaadi` remain `CANDIDATE` with `extraction_enabled=False`).
- **Backend files modified/created:**
  - `backend/config/settings.py` (`SERPER_API_KEY`, `DEMO_FIXTURES_ENABLED`, `LIVE_DISCOVERY_CACHE_TTL_SECONDS`)
  - `backend/apps/catalog/services/live_discovery.py` (`discover_and_ingest_listings`, `build_discovery_query`, TTL cache, approved-source enforcement)
  - `backend/apps/catalog/services/search.py` (fixture isolation in `get_eligible_listing_candidates`)
  - `backend/apps/catalog/views.py` (fixture isolation in `ListingViewSet.get_queryset`)
  - `backend/apps/catalog/serializers.py` (fixture route isolation and host-relative `fixture-images` URL rewriting)
  - `backend/apps/discovery/services/search.py` (live discovery wiring; removed `FR02_CLARIFICATION_ENABLED`, `FR02_GATE_REASON`, `clarification` payload)
  - `backend/apps/discovery/services/summarizer.py` (removed `is_mocked`, `clarification_active`, `deterministic_mock` mode)
  - `backend/apps/discovery/views.py` (removed `clarification` from `SearchOptionsView`)
  - `backend/apps/catalog/tests/test_live_discovery.py` (6 new regression tests)
  - `backend/apps/discovery/tests/test_search_api.py`, `backend/apps/discovery/tests/test_summarizer.py`
- **Android files modified/created:**
  - `android/app/build.gradle.kts` (externalized `API_BASE_URL` Gradle property)
  - `android/app/src/main/AndroidManifest.xml`, `android/app/src/main/res/xml/network_security_config.xml` (local dev cleartext restriction)
  - `android/app/src/main/java/com/clothingfinder/app/data/search/api/SearchDtos.kt`, `android/app/src/main/java/com/clothingfinder/app/ui/search/SearchViewModel.kt`
  - `android/app/src/main/java/com/clothingfinder/app/ui/listings/ListingScreens.kt`, `android/app/src/main/java/com/clothingfinder/app/ui/search/SearchScreen.kt`
  - `android/app/src/test/java/com/clothingfinder/app/SearchDtoTest.kt`, `SearchRepositoryTest.kt`, `SearchViewModelTest.kt`, `ColourGuidanceTest.kt`, `android/app/src/androidTest/java/com/clothingfinder/app/SearchScreensTest.kt`


## Retailer Validation & Live Integration Verification (2026-11-29)

- **Scope:** Empirical validation of all three candidate retailers (`pk.sapphireonline.pk`, `outfitters.com.pk`, `pk.khaadi.com`), minimal live Serper API check (`gl=pk`), audit of code vs. handoff claims (`is_mocked`/`clarification_active`/`DeterministicSearchSummarizer`), configuration verification (`API_BASE_URL`, `network_security_config.xml`, 4s discovery budget, approved-source gating), and full regression suite runs.
- **Retailer Validation Findings (all sources remain `CANDIDATE`, `extraction_enabled=False`):**
  - `Khaadi` (`pk.khaadi.com`): `robots.txt` HTTP 200; ToS at `terms-condition-pk.html`; tested `/kurta/1-26-412-A-A1-VG_MULTI.html` and `/kurta/1-26-412-A-B1-VG_MULTI.html` (HTTP 200). Full `schema.org/Product` JSON-LD extracted (`name`, `description`, `price_amount`, `currency=PKR`, `stock_status=IN_STOCK`, `image_url`, `purchase_url`) and passed `normalize_product()`. Images accessible (`HEAD 200 image/jpeg`). Recommended for human approval (strip `?source=` params per `robots.txt`).
  - `SAPPHIRE` (`pk.sapphireonline.pk`): `robots.txt` HTTP 200; tested `/collections/unstitched-shop-by-category-sale/products/0000USGDADD8.html` and `0002472FUS4B.html` (HTTP 200). No `Product` JSON-LD, no `og:image`/`product:price` meta tags, lazy-loaded `data:image/png;base64,...` image placeholders; `normalize_product()` returned `None`. Not compatible with existing extractor without custom parser.
  - `Outfitters` (`outfitters.com.pk`): `robots.txt` HTTP 200 (Shopify storefront requiring UCP/MCP agent interfaces); ToS at `pages/terms-conditions`; direct HTTP requests to `/collections/women`, `/collections/women.json`, and `/products/f0155-309` returned `HTTP 429 Too Many Requests`. Blocked by rate-limiting/anti-bot control.
- **Serper Verification:** Minimal live request (`q='women kurta Pakistan clothing'`, `gl=pk`, `num=5`) via `backend/scripts/verify_serper.py` returned `HTTP 200`, 5 organic results, `credits: 1` remaining. No credentials exposed.
- **Code Consistency Audit:** Verified `backend/apps/discovery/services/summarizer.py` (`DeterministicSearchSummarizer`, `provider_mode="deterministic"`), `backend/apps/discovery/views.py`, `backend/apps/discovery/services/search.py`, and `android/app/src/main/java/com/clothingfinder/app/data/search/api/SearchDtos.kt` already have `is_mocked`, `clarification_active`, and `ClarificationStatusDto` removed; reconciled stale notes in `LIVE_INTEGRATION_HANDOFF.md`.
- **Verification Commands:**
  - `python manage.py check` → `System check identified no issues (0 silenced).`
  - `python manage.py makemigrations --check --dry-run` → `No changes detected`
  - `python manage.py test apps --noinput` → `Ran 179 tests in 185.041s — OK`
  - `./android/gradlew -p android testDebugUnitTest assembleDebug lintDebug --offline` → `BUILD SUCCESSFUL in 10s`
  - `./android/gradlew -p android testDebugUnitTest --rerun-tasks --offline` → `BUILD SUCCESSFUL in 1m 21s` (`Suites: 26, Tests: 86, Failures: 0, Errors: 0, Skipped: 0`)


## BUG-07 — Password Reset / Login Defect Fix (2026-11-29)

- **Scope:** Physical-device bug fix. After a successful password reset, login with the new password repeatedly returned HTTP 400. Subsequent reset attempts also returned HTTP 400.
- **Root Causes (two independent issues):**
  1. **Backend — `TokenSerializer.token` had `trim_whitespace=False`.** When a user copies a reset token from an email body and surrounding whitespace or newlines are included, `consume_token()` computes a SHA-256 digest of `" rawtoken\n"` which never matches any stored digest → `ValueError: "Invalid or expired token."` → HTTP 400.
  2. **Android — `AuthRepository` had no HTTP error body parsing.** When the backend returns HTTP 400 with `{"non_field_errors": ["Invalid email or password."]}` or `{"detail": "Invalid or expired token."}`, Retrofit threw a generic `HttpException`. The ViewModel caught it and displayed the raw generic message instead of the server's meaningful error. Additionally, auth endpoints did not trim email/token strings before sending.
- **Files Changed (5):**
  - `backend/apps/accounts/serializers.py` — `TokenSerializer.token`: `trim_whitespace=False` → `trim_whitespace=True`
  - `backend/apps/accounts/tests/test_auth_api.py` — Added `test_full_password_reset_then_login_with_new_password_and_pasted_token_whitespace` (regression test; confirmed failing before fix)
  - `android/app/src/main/java/com/clothingfinder/app/data/auth/AuthRepository.kt` — Added `safeAuthCall`/`extractErrorDetail` with priority-key JSON parsing; all 10 auth method implementations route through `safeAuthCall`; email and token trimmed before sending
  - `android/app/src/main/java/com/clothingfinder/app/ui/auth/AuthScreens.kt` — Token field: `singleLine = true`, `autoCorrectEnabled = false`; `LaunchedEffect` clears fields on success; email/password fields set `KeyboardType.Email`/`Password` with `autoCorrectEnabled = false`
  - `android/app/src/test/java/com/clothingfinder/app/AuthRepositoryTest.kt` — Added `loginSurfacesSafeUserFacingMessageOnHttp400` and `resetPasswordSurfacesDetailAndFieldErrorsAndTrimsToken` (confirmed failing before fix)
- **Test Results (after fix):**
  - `python manage.py test apps.accounts --noinput` → `Ran 45 tests in 79.240s — OK` (includes new regression test)
  - Android `testDebugUnitTest` → `BUILD SUCCESSFUL` — Total: 88 tests, Failures: 0, Errors: 0
- **Commit:** `5d2aedf` on `dev/zain` — `fix(auth): trim token whitespace and surface meaningful HTTP 400 errors (BUG-07)`
- **Not pushed** — awaiting human review and approval.
- **Human approval required** before marking slice Accepted.
