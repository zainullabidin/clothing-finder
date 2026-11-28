# Clothing Finder — Master Plan History

## Version 1.0 — Initial repository transfer

Date: 25 November 2026
Source: D4 corrected 16-slice implementation baseline, 15 November 2026.

Changes:
- Transferred the 16-slice register.
- Preserved four batches.
- Preserved Member A-D allocation.
- Recorded cross-slice dependencies and execution order.
- Recorded FR-01 through FR-19 ownership.
- Recorded NFR-01 through NFR-04 targets.
- Preserved accepted ADR-001 through ADR-005.
- Recorded HITL/AFK policy reference.
- Established slice status and evidence requirements.

This entry records documentation initialization, not feature implementation or slice acceptance.

## Future change record template

### Version X.Y

- Date:
- Requested by:
- Changed by:
- Reason:
- Affected slices:
- Affected FR/AC:
- Affected NFR:
- Affected ADR:
- Previous behavior:
- Proposed change:
- Human approval:
- Approval evidence:
- Test impact:
- Migration/integration impact:
- Git commit:

No change to accepted architectural decisions is effective without the required human approval.

## Version 1.1 — Phase 01-A reconciliation

Date: 26 November 2026
Requested by: Project owner
Changed by: Codex documentation reconciliation; pending human review
Reason: Reconcile confirmed Phase 01 decisions and the team's single-PC operating model without implementing features.

Changes:
- Corrected the approved server database from MySQL to the existing PostgreSQL configuration.
- Recorded S-01 AI-assisted summarization while preserving FR-02's client-evidence condition.
- Recorded S-02 Serper.dev `gl=pk`, optional city targeting and Python URL-processing direction while retaining retailer permission/feasibility gates.
- Resolved missing `last_successful_source_check_at` behavior for S-03: attempt refresh; failed attempts do not advance it.
- Recorded S-04 email/password, Google OAuth 2.0/OIDC, email recovery, guest, backend authorization, safe linking and account-isolation scope.
- Preserved the 16 slices, four batches, Member A-D allocation and Phase 01 order.
- Added the shared-PC sequential-operator workflow, Git checkpoints, evidence ownership and controlled handovers.
- Preserved all unrelated open questions and all five accepted logical ADRs; ADR-002 and ADR-004 received scoped Phase 01 implementation amendments.

Human review: Pending
Implementation impact: Documentation/configuration reconciliation only; no application behavior, dependency, database or migration change.

## Version 1.2 — Phase 01 authentication decisions

Date: 26 November 2026
Requested by: Project owner
Changed by: Codex documentation update; pending human review
Affected slice: S-04
Affected requirements: FR-09 foundation; AC-09.8–AC-09.18
Affected ADR: ADR-004 scoped implementation amendment; accepted logical boundary unchanged

Changes:
- Approved a custom Django user model before the first project migration.
- Approved JWT API authentication.
- Required email verification.
- Required existing users to authenticate and link Google manually through Account Settings.
- Prohibited automatic linking based on matching email addresses.
- Allowed new account creation through verified Google sign-in when no identity/account collision exists.
- Retained JWT lifetime/refresh/revocation, email provider, verification expiry, recovery limits and remaining linking details as implementation decisions requiring recommendations or approval.

Human review: Pending
Implementation impact: Documentation only; no code, dependency, migration, database, staging or commit action.

## Version 1.6 — S-02 fixture-backed vertical-slice implementation

Date: 26 November 2026
Requested and authorized by: Project owner
Changed by: Codex autonomous implementation; pending human acceptance
Affected slice: S-02
Affected requirements: FR-04, FR-12, FR-13; shared contracts for S-01 and S-03

Changes:
- Established the centralized Django catalog/retrieval models, services, fixture data and public listing/detail contracts.
- Added approved Serper request construction and safeguards without making a live Serper call or consuming allowance.
- Implemented structured-data/metadata/HTML extraction and truthful normalization with provenance and failure records.
- Added and applied the reviewed initial catalog migration to the shared development database.
- Created the Kotlin/Compose Android list/detail vertical slice, including loading, empty, error, missing/unavailable and actionable route states.
- Verified the fixture-backed backend-to-emulator flow and the aggregate backend/Android regression suites.

Boundaries preserved:
- SAPPHIRE, Outfitters and Khaadi remain disabled validation candidates pending separate live-extraction approval.
- No access restriction was bypassed; no product fact, price, stock state or source timestamp was invented.
- S-03 refresh orchestration, S-01 and remaining S-04 were not implemented.
- No S-02 staging, commit or push occurred.

Human review: Pending
Implementation impact: S-02 acceptance candidate is ready for review using deterministic local fixtures; live-source validation and NFR-01 evidence remain conditional gates.

## Version 1.7 — Remaining S-04 authentication implementation

Date: 27 November 2026
Requested and authorized by: Project owner
Changed by: Codex autonomous implementation; pending human acceptance
Affected slice: S-04
Affected requirements: AC-09.8–AC-09.18

Changes:
- Implemented the approved self-managed email/password, required verification, recovery, JWT, logout, Google sign-in and manual-linking backend contracts.
- Added database-backed one-time tokens, request limits, refresh rotation/blacklisting and account-isolation enforcement.
- Added the Android authentication and Account Settings flows with Credential Manager and Android-Keystore token encryption.
- Applied the reviewed accounts and SimpleJWT blacklist migrations.
- Preserved public guest browsing, S-02 behavior and the prohibition on automatic email-based Google linking.

Human review: Pending
Implementation impact: remaining S-04 is ready for configured SMTP/Google integration and Android device acceptance; deployment credentials remain external inputs.

## Version 1.8 — S-01 search and deterministic summarization implementation

Date: 27 November 2026
Requested and authorized by: Project owner
Changed by: Codex autonomous implementation; pending human acceptance
Affected slice: S-01 (next slice queued: S-03)
Affected requirements: FR-01 (AC-01.1–AC-01.5), FR-03 (AC-03.1–AC-03.6); FR-02 remains gated

Changes:
- Added centralized `apps.catalog.services.search.get_eligible_listing_candidates` gateway enforcing FR-04 listing eligibility and BR-01 exclusion of shoes/accessories.
- Implemented `apps.discovery` (`SearchOptionsView`, `ClothingSearchView`, `SearchRequestSerializer`, `execute_clothing_search`) preserving entered criteria, labelling closest alternatives with unmet criteria, detecting preference conflicts without silent modification, and supporting optional `city` targeting.
- Implemented provider-independent `SearchSummarizer` and `DeterministicMockSummarizer` in `apps.discovery.services.summarizer` with sanitized non-personal `SummarizationInput` and zero external/paid AI calls.
- Kept FR-02 AI-assisted style clarification explicitly disabled (`FR02_CLARIFICATION_ENABLED = False`).
- Added Android search DTOs, Retrofit `SearchApi`, `SearchRepository`, `SearchViewModel`, `SearchScreen`, and navigation entry from `ListingListScreen` while preserving S-02 and S-04 behavior.
- Added no database migrations; `makemigrations --check --dry-run` confirmed zero schema drift.

Boundaries preserved:
- S-03 freshness triggering/orchestration was not started.
- Live AI provider selection, privacy policy, FR-02 client evidence, and live retailer extraction remain gated.
- No files were staged, committed, pushed, reset, or cleaned.

Human review: Pending (`Under Review`)
Implementation impact: S-01 is ready for human acceptance and pre-S-03 handover.

## Version 1.4 — Phase 01-C approvals and implementation gate

Date: 26 November 2026
Requested by: Project owner
Changed by: Codex documentation update; pending human review
Affected slices: S-02, S-03, S-04 and Phase 01 integration sequencing
Affected requirements: FR-04, FR-09, FR-10, FR-12, FR-13, FR-16; NFR-01, NFR-04
Affected ADRs: scoped implementation amendments to ADR-002 and ADR-004; accepted logical decisions unchanged

Changes:
- Approved a limited S-04 custom-user foundation before S-02.
- Recorded the order S-04 Foundation -> S-02 -> remaining S-04 -> S-01 -> S-03 -> Phase 01 integration.
- Preserved all 16 slices, four batches, Member A-D allocations and accepted ADRs.
- Approved SAPPHIRE, Outfitters and Khaadi as validation candidates while preserving separate live-extraction approval.
- Approved all Phase 01-C S-02 and S-04 defaults and deferred logout-all-devices.
- Reconciled listing API pagination (default/max 20) with initial Serper discovery (`num=10`, `page=1`).
- Restricted synchronous retrieval to four seconds with no retry; retained 10-second/two-retry limits only for controlled worker retrieval so NFR-01 is not silently contradicted.
- Kept freshness triggers/orchestration in S-03 while S-02 supplies shared timestamps and attempt contracts.
- Defined password-reset supersession, single-use and post-success revocation behavior.
- Distinguished rotated-token reuse rejection from unimplemented token-family compromise detection.
- Verified read-only that Django built-in migrations are already applied to the shared PostgreSQL database; recorded the resulting custom-user migration blocker.

Implementation impact: documentation and planning only. No code, test, dependency, migration or database change was made.
Human review: Pending

## Version 1.5 — Authorized development database rebuild

Date: 26 November 2026
Requested and authorized by: Project owner
Changed by: Codex database operation and evidence update; pending human review
Affected slice: S-04 Foundation readiness
Affected files: workflow evidence only

Changes:
- Confirmed the shared PostgreSQL database was exclusive, disposable and contained only reproducible Django framework metadata.
- Created a protected custom-format backup and recorded its SHA-256 checksum.
- Restored the archive into a newly created verification database and matched every table count and locale property exactly.
- Removed only the task-created verification database after successful verification.
- Dropped and recreated only `clothing_finder`, preserving owner, UTF-8 encoding and C locale properties.
- Verified the rebuilt database contains no application or framework tables and all Django migrations are unapplied.
- Preserved the verified recovery backup outside the repository.

Restrictions honored: no migration generation/execution, application/test code, dependencies, unrelated databases, server-wide configuration, staging, commit, retailer access or Serper use.

Human review: Pending
Implementation impact: the migration-state blocker is resolved; S-04 Foundation code/tests and all migration actions remain separately gated.

## Version 1.3 — Phase 01-B operational decisions

Date: 26 November 2026
Requested by: Project owner
Changed by: Codex documentation update; pending human review
Affected slices: S-02, S-04
Affected requirements: FR-04/FR-12/FR-13 and FR-09 foundation
Affected ADRs: ADR-002 and ADR-004 scoped operating amendments; logical boundaries unchanged

Changes:
- Approved an existing SMTP account for initial real email, with credentials in environment variables.
- Required console/in-memory email for automated tests and prohibited a paid transactional email provider initially.
- Limited Serper to its free allowance; prohibited paid credits, automatic upgrades and paid usage without explicit owner approval.
- Required server-side Serper credentials and usage/allowance reporting where available.
- Required Codex to propose a small representative Pakistani retailer sample with domains, discovery evidence, access status, feasibility and limitations.
- Required human approval before live extraction and prohibited bypassing access restrictions.

Still pending:
- Exact SMTP account/configuration, verification expiry/resend behavior and recovery limits.
- Proposed retailer sample and per-retailer live-extraction approval.
- Extraction dependencies, timeouts/retries and source-specific contracts.

Human review: Pending
Implementation impact: Documentation only; no code, dependency, migration, database, staging or commit action.

## Version 1.9

Date: 2026-11-27
Requested by: Project owner
Changed by: Antigravity (Gemini 2.5 Pro continuation agent)
Affected slices: S-03
Affected requirements: FR-13, NFR-04

Changes:
- Implemented S-03 Listing Freshness.
- Created `backend/apps/catalog/services/freshness.py` with `needs_refresh`, `_perform_refresh`, `attempt_refresh_async`.
- Created `backend/apps/catalog/tests/test_freshness.py` with 17 TDD tests.
- Modified `backend/apps/catalog/views.py`: `ListingViewSet.retrieve` triggers non-blocking S-03 refresh for eligible listings.
- S-03 status changed from Not Started → Under Review.
- Plan version incremented 1.8 → 1.9.
- Full backend regression: 89/89 tests pass.
- Android regression: BUILD SUCCESSFUL, lint clean.
- No new migrations, no live extraction, no staged/committed/pushed changes.

Human review: Pending

## Version 1.9 (S-03 Remediation & Concurrency Audit Addendum — 2026-11-27)

- Updated by: Antigravity continuation session
- Affected slices: S-03 (`Under Review`)
- Changes:
  - Recorded S-03 audit remediation: single `SourceCheckAttempt` per refresh (`persist_extracted_listing(..., record_attempt=False)`), `NormalizationRejected` `FAILED` handling, in-process concurrent refresh deduplication, abandoned `STARTED` cleanup (`AbandonedAttempt`), thread DB connection cleanup (`connections.close_all()`), and deterministic NFR-04 fixture-backed integration tests (`4/4 = 100.0%`).
  - Updated `plan.md` open-item wording to reflect single-process concurrency completion, cross-process TOCTOU note (non-blocking until multi-worker topology is approved), live-source NFR-04 gate, and `AC-13.5` deferral to S-06.
  - Preserved test evidence: `22/22` freshness tests, `94/94` backend regression, `BUILD SUCCESSFUL` Android unit/build/lint, `manage.py check` / `makemigrations --check --dry-run` / `pip check` clean.
- Human review: Pending (`S-01`–`S-04` all `Under Review`)

## Version 2.0 (S-05 Favourite Management — 2026-11-28)

- Updated by: Antigravity
- Affected slices: S-05 (`Under Review`)
- Changes:
  - Implemented S-05 backend (`/api/v1/favourites/` and `/api/v1/favourites/{id}/`) in `apps/wardrobe` with JWT auth, user isolation, duplicate prevention, and `ListingSerializer` reuse.
  - Implemented S-05 Android data layer (`FavouriteDtos`, `FavouriteApi`, `FavouriteRepository`), `AppContainer.favourites`, `FavouritesViewModel`, `FavouritesScreen`, shared favourite state on `ListingListViewModel` / `ListingDetailViewModel` / `ListingScreens`, and `AppNavigation` `"favourites"` route + logout cache clear.
  - Added 6 backend tests (`apps.wardrobe`) and 2 Android test suites (`FavouriteRepositoryTest`, `FavouritesViewModelTest`).
  - Full backend regression: `100/100` passed; Android `testDebugUnitTest assembleDebug lintDebug --offline`: `BUILD SUCCESSFUL`.
  - Updated `S-05` status in `plan.md` from `Not Started` → `Under Review`. S-06, S-07, and S-08 remain `Not Started`.
- Human review: Pending

## Version 2.1 (S-06 Offline Access & Logout Protection — 2026-11-28)

- Updated by: Antigravity
- Affected slices: S-06 (`Under Review`)
- Changes:
  - Implemented `OfflineCacheStore` / `SqliteOfflineCacheStore` (`clothing_finder_cache.db`) keyed by `account_id` with zero new Gradle dependencies.
  - Updated `ListingRepository`, `FavouriteRepository`, `AppContainer`, `ListingViewModels`, `ListingScreens`, `FavouritesViewModel`, `FavouritesScreen`, and `AppNavigation` for offline read access, offline cache indicators, logout cache locking, and reauthentication restoration.
  - Added `OfflineAccessTest.kt` covering persistence, offline reads, storage failure safety, logout locking, account isolation, reauthentication, and ViewModel states.
  - Android `testDebugUnitTest assembleDebug lintDebug --offline`: `BUILD SUCCESSFUL in 5m 52s`.
  - Updated `S-06` status in `plan.md` from `Not Started` → `Under Review`. S-07 and S-08 remain `Not Started`.
- Human review: Pending


## Version 2.2 (S-07 Account Deletion — 2026-11-28)

- Updated by: Antigravity
- Affected slices: S-07 (`Under Review`)
- Changes:
  - Implemented `DeleteAccountView` (`DELETE /api/v1/auth/account/delete/`) with atomic refresh-token blacklisting and cascade deletion of user-owned records (`Favourite`, `EmailActionToken`, `GoogleIdentity`).
  - Implemented Android account deletion flow (`AuthApi.deleteAccount`, `AuthRepository.deleteAccount`, `OfflineCacheStore.clearAccount`, `AccountViewModel` confirmation & `deletedUserId`, `AccountScreen` confirmation UI, `AppNavigation` cache/session wipe and back-stack clear).
  - Added 7 backend tests (`test_account_deletion.py`) and 7 Android unit tests (`AccountDeletionTest.kt`).
  - Backend regression: `107/107` passed; Android `testDebugUnitTest assembleDebug lintDebug --offline`: `BUILD SUCCESSFUL in 1m 15s`.
  - Updated `S-07` status in `plan.md` from `Not Started` → `Under Review`. S-08 remains `Not Started`.
- Human review: Pending


## Version 2.3 (S-08 Favourite Synchronization — 2026-11-28)

- Updated by: Antigravity
- Affected slices: S-08 (`Under Review`)
- Changes:
  - Added `pending_favourite_ops` table (`DB_VERSION = 2`) in `OfflineCacheStore.kt` with `clearAccount` cleanup for S-07 deletion safety.
  - Implemented offline favourite addition/removal queueing, `Mutex`-protected `syncPending`, `MAX_AUTO_RETRIES = 3`, `401` reauthentication preservation, account isolation, and server reconciliation in `FavouriteRepository.kt`.
  - Wired `ConnectivityManager.NetworkCallback` auto-sync in `AppContainer.kt`, post-login sync in `AppNavigation.kt`, and `SyncStatusBanner` / `retrySync()` in `FavouritesViewModel.kt` + `FavouritesScreen.kt`.
  - Added `FavouriteSyncTest.kt` (9 scenarios) and `test_deleted_account_cannot_recreate_or_sync_favourites` in `test_favourites_api.py`.
  - Fixed server-reconciliation race condition in `FavouriteRepository.kt` during independent audit.
  - Backend regression: `108/108` passed; Android `testDebugUnitTest assembleDebug lintDebug --offline`: `BUILD SUCCESSFUL`.
  - Updated `S-08` status in `plan.md` from `Not Started` → `Under Review`.
- Human review: Pending (physical-device / instrumented acceptance testing pending)
