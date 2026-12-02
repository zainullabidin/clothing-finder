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


## Version 2.4 (S-09 Current Outfit Creation & Customization — 2026-11-28)

- Updated by: Antigravity
- Affected slices: S-09 (`Under Review`)
- Changes:
  - Created Django `apps.outfit` (`Outfit`, `OutfitItem`, initial migration `0001_initial.py`, serializers reusing `ListingSerializer`, and authenticated user-owned views for list/create/retrieve/delete/add/remove/replace).
  - Registered `apps.outfit` in `backend/config/settings.py` and `/api/v1/outfit/` routes in `backend/config/urls.py`.
  - Implemented Android outfit data layer (`OutfitDtos`, `OutfitApi`, `OutfitRepository`), `SqliteOfflineCacheStore` `DB_VERSION = 3` (`cached_outfits` + `clearAccount`), `AppContainer.outfit`, `OutfitListViewModel` / `OutfitDetailViewModel`, `OutfitListScreen` / `OutfitDetailScreen`, `"Add to Outfit"` integration on `ListingDetailViewModel` / `ListingDetailScreen`, and `AppNavigation` routes + session clearing.
  - Added 23 backend tests (`test_outfit_api.py`) and 6 Android unit tests (`OutfitRepositoryTest.kt`, `OutfitViewModelTest.kt`).
  - Backend regression: `131/131` passed; Android `testDebugUnitTest assembleDebug lintDebug --offline`: `BUILD SUCCESSFUL in 2m 52s`.
  - Updated `S-09` status in `plan.md` from `Not Started` → `Under Review`. S-10 through S-16 remain `Not Started`.
- Human review: Pending


## Version 2.5 (S-10 Currency & Outfit Budget — 2026-11-28)

- Updated by: Antigravity
- Affected slices: S-10 (`Under Review`)
- Changes:
  - Created Django `apps.currency` with isolated `FrankfurterV2Client`, `evaluate_outfit_budget` (`Decimal` `ROUND_HALF_UP`, dated rate preservation, mixed-currency support, truthful incomplete-total & budget-status handling), and authenticated owner-scoped `GET /api/v1/outfit/<outfit_pk>/budget/`.
  - Implemented Android `CurrencyDtos`, `CurrencyApi`, `CurrencyBudgetRepository`, `AppContainer.currency`, `BudgetEvaluationState` in `OutfitDetailViewModel`, and `OutfitBudgetCard` / `OutfitBudgetSummary` in `OutfitDetailScreen`.
  - Added 15 backend tests (`test_currency_budget.py`) and 4 Android unit tests (`CurrencyBudgetTest.kt`).
  - Full backend regression (`apps`): `149/149` passed; Android `testDebugUnitTest assembleDebug lintDebug --offline`: `BUILD SUCCESSFUL in 2m 59s`.
  - Updated `S-10` status in `plan.md` from `Not Started` → `Under Review`. S-11 through S-16 remain `Not Started`.
- Human review: Pending


## Version 2.6 (S-10 Currency & Outfit Budget — Independent QA Audit — 2026-11-28)

- Updated by: Antigravity
- Affected slices: S-10 (`Under Review`, unchanged)
- Changes:
  - **Independent QA audit** of S-10 implementation; inspected all AC-14.1–AC-14.9 against backend `services.py`/`views.py` and Android `CurrencyBudgetRepository.kt`/`OutfitViewModels.kt`/`CurrencyBudgetTest.kt`.
  - **Fixed 3 Android defects (+ 1 induced test defect):**
    1. `CurrencyBudgetRepository.kt` — HTTP 401 not mapped to `AuthenticationRequiredException`; fix: `catch (http: HttpException) { if (http.code() == 401) throw AuthenticationRequiredException(...) }`.
    2. `OutfitViewModels.kt` — stale budget result not cancelled on outfit mutation; fix: `private var budgetJob: Job?` + `budgetJob?.cancel()` on `addItem/removeItem/replaceItem`.
    3. `OutfitViewModels.evaluateBudget()` — no local input validation; fix: `toBigDecimalOrNull()` check rejects non-decimal/negative budget strings before API call.
    4. `CurrencyBudgetTest.kt` — test used non-numeric string `"incomplete"` as mock discriminator, broken by fix #3; fix: replaced with `callCount` counter; also replaced deprecated `ResponseBody.create(null, "{}")` with `"{}".toResponseBody(null)`.
  - **Added 3 regression tests** to `CurrencyBudgetTest.kt` (total Android currency tests: 7):
    - `invalidBudgetRejectedLocallyWithoutCallingApi`
    - `http401FromCurrencyApiMapsToAuthenticationRequired`
    - `evaluateBudgetTransitionsThroughLoadedCompleteAndIncompleteStates` (fixed)
  - **OQ-05 items reconciled:** cross-request caching correctly absent (ADR-005); latest rate, rounding, fallback, and freshness SLA remain formally open but implementation is truthful.
  - **Full verification after fixes:**
    - Backend (`python manage.py test apps`): `Ran 149 tests in 415.767s — OK`
    - Android unit tests (`testDebugUnitTest --offline`): `BUILD SUCCESSFUL in 42s` — 55/55 passed
    - Android `assembleDebug lintDebug --offline`: `BUILD SUCCESSFUL in 24s` — no lint errors
  - S-10 status remains `Under Review`; human acceptance, live Frankfurter network verification, and physical-device UI verification remain pending.
- Human review: Pending


## Version 2.7 (S-11 Complete Outfit Suggestions — Blocked — 2026-11-28)

- Updated by: Antigravity (human-authorized 2026-11-28)
- Affected slices: S-11 (`Blocked`, was `Not Started`)
- Changes:
  - **S-11 recorded as `Blocked`** per AGENTS.md §5–6 and PRD FR-07 conditional-feature gate.
  - FR-07 is explicitly conditional on identifiable client evidence (OQ-01 unresolved). AGENTS.md prohibits activating conditional features without evidence. PRD FR-07 §Open implementation also leaves item categorization, duplicate handling, and incomplete candidate handling unspecified.
  - **No code changes:** no backend endpoint, schema change, Android UI, or test files introduced for S-11.
  - **Partial AC coverage via S-09** (without activating FR-07): AC-03.6, AC-07.4, AC-07.5, AC-07.7 are satisfied by the existing manual outfit creation implementation.
  - **Remaining ACs blocked:** AC-07.1, AC-07.2, AC-07.3, AC-07.6, AC-07.8 require the active suggestion pathway and cannot be satisfied until FR-07 is unblocked.
  - Updated `plan.md` S-11 row to `Blocked` and expanded S-11 notes with blocker details.
  - S-12 through S-16 remain `Not Started` and are untouched.
- Unblocking conditions:
  1. Human supplies identifiable client evidence for FR-07 (OQ-01 resolution).
  2. Item-categorization mechanism approved (top/bottom/one-piece detection on `Listing`).
  3. Duplicate handling and maximum suggestion item counts decided.
- Human review: N/A — documentation-only entry; no implementation to review.


## Version 2.8 (S-12 Colour & Skin-Tone Guidance — 2026-11-28)

- Updated by: Antigravity
- Affected slices: S-12 (`Under Review`); S-11 remains `Blocked`; S-13–S-16 remain `Not Started`
- Changes:
  - Implemented FR-08 optional colour and skin-tone advisory guidance in Django `apps.discovery` (`guidance.py`, `ColourGuidanceRequestSerializer`, `ColourGuidanceView` at `GET /api/v1/guidance/colour/`, and `colour_options` / `skin_tone_options` in `SearchOptionsView`).
  - Integrated Android DTOs, `SearchApi`, `SearchRepository`, `SearchViewModel` (`GuidanceUiState` + `selectColourGuidance` / `selectSkinToneGuidance` / `clearGuidance` / `refreshGuidance`), and `OptionalGuidanceSection` in `SearchScreen.kt`.
  - Added 9 backend tests (`test_colour_guidance.py`) and 3 Android unit tests (`ColourGuidanceTest.kt`).
  - Backend full regression (`apps`): `158/158` passed (`292.263s`); Android `testDebugUnitTest assembleDebug lintDebug --offline`: `BUILD SUCCESSFUL in 3m 52s`.
  - Updated `plan.md` S-12 status from `Not Started` → `Under Review`.
- Human review: Pending


## Version 2.9 (S-13 Clothing Comparison — 2026-11-28)

- Updated by: Antigravity
- Affected slices: S-13 (`Under Review`); S-11 remains `Blocked`; S-14–S-16 remain `Not Started`
- Changes:
  - Implemented FR-17 guest-accessible temporary comparison (max 3 items) in Django `apps.catalog` (`services/comparison.py`, `ComparisonRequestSerializer`, `ListingComparisonView` at `POST /api/v1/listings/compare/`).
  - Implemented Android comparison data layer (`ComparisonDtos`, `ComparisonApi`, `ComparisonRepository`), `AppContainer.comparison`, `ComparisonViewModel`, `ComparisonScreen`, and integration in `ListingDetailViewModel`, `ListingScreens`, and `AppNavigation`.
  - Added 4 backend tests (`test_comparison.py`) and 3 Android unit tests (`ComparisonTest.kt`).
  - Backend full regression (`apps`): `162/162` passed (`346.256s`); Android `testDebugUnitTest assembleDebug lintDebug --offline`: `BUILD SUCCESSFUL in 3m 19s`.
  - Updated `plan.md` S-13 status from `Not Started` → `Under Review`.
- Human review: Pending


## Version 2.10 (S-14 Personal Size Profile — 2026-11-28)

- Updated by: Antigravity
- Affected slices: S-14 (`Under Review`); S-11 remains `Blocked`; S-15–S-16 remain `Not Started`
- Changes:
  - Added `SizeProfile` model + migration `0003_sizeprofile.py` (with `CASCADE` deletion for S-07), `SizeProfileSerializer`, and authenticated `SizeProfileView` (`/api/v1/auth/size-profile/`) in `apps.accounts`.
  - Exposed `available_sizes` / `available_sizes_display` on `ListingDetailSerializer` in `apps.catalog`.
  - Implemented Android `SizeProfileDtos`, `SizeProfileApi`, `SizeProfileRepository`, `AppContainer.sizeProfile`, `SizeProfileViewModel`, `SizeProfileScreen`, `AccountScreen` link, `ListingDetailScreen` preference + retailer size display, and logout/deletion cache cleanup in `AppNavigation`.
  - Added 5 backend tests (`test_size_profile.py`) and 4 Android unit tests (`SizeProfileTest.kt`).
  - Backend full regression (`apps`): `167/167` passed (`304.921s`); Android `testDebugUnitTest assembleDebug lintDebug --offline`: `BUILD SUCCESSFUL in 2m 55s`.
  - Updated `plan.md` S-14 status from `Not Started` → `Under Review`.
- Human review: Pending


## Version 2.11 (S-15 Shopping Checklist — 2026-11-28)

- Updated by: Antigravity
- Affected slices: S-15 (`Under Review`); S-11 remains `Blocked`; S-16 remains `Not Started`
- Changes:
  - Implemented device-local offline shopping checklist in Android (`ChecklistEntity`, `ChecklistSqliteStore`, `ChecklistDataSource`, `ChecklistRoomRepository`, `AppContainer.checklist`, `ChecklistViewModel`, `ChecklistScreen`).
  - Added `"Shopping Checklist"` navigation from `OutfitDetailScreen` (`checklist/{outfitId}` in `AppNavigation.kt`) and checklist reconciliation on outfit load/add/remove/replace in `OutfitDetailViewModel`.
  - Added 12 Android unit tests in `ChecklistTest.kt`.
  - Android `testDebugUnitTest assembleDebug lintDebug --offline`: `BUILD SUCCESSFUL in 46s` (`76/76` unit tests passed); Django `manage.py check`: `0` issues.
  - Documented OQ-24 (logout/deletion lifecycle for local checklist) as open and unimplemented.
  - Updated `plan.md` S-15 status from `Not Started` → `Under Review`.
- Human review: Pending


## Version 2.12 (S-16 Inaccurate Listing Reports — 2026-11-28)

- Updated by: Antigravity
- Affected slices: S-16 (`Under Review`); S-11 remains `Blocked`
- Changes:
  - Added `ListingReport` model + migration `0002_listingreport.py`, `ListingReportAdmin`, `ListingReportCreateSerializer`, and authenticated `ListingReportView` (`POST /api/v1/listings/<uuid:listing_id>/report/`) in `apps.catalog`.
  - Implemented Android `ReportDtos`, `ReportApi`, `ListingReportRepository`, `AppContainer.reports`, `ReportViewModel`, `ReportListingDialog`, and `ListingDetailScreen` + `AppNavigation` integration.
  - Added 6 backend tests (`test_reports.py`) and 10 Android unit tests (`ReportTest.kt`).
  - Backend full regression (`apps`): `173/173` passed (`216.644s`); Android `testDebugUnitTest assembleDebug lintDebug --offline`: `BUILD SUCCESSFUL in 2m 18s` (`86/86` unit tests passed).
  - Updated `plan.md` S-16 status from `Not Started` → `Under Review`.
- Human review: Pending


## Version 2.13 (Master Project Execution — Design System, UI/UX Polish & Full Verification — 2026-11-28)

- Updated by: Antigravity
- Affected slices: S-01–S-10, S-12–S-16 (`Under Review`, recommended for human acceptance); S-11 remains `Blocked`
- Changes:
  - Established Apple-inspired minimalist fashion design system in `Theme.kt` and reusable components in `Components.kt` (`FashionScaffold`, `FashionCard`, `FashionPrimaryButton`, `FashionSecondaryButton`, `FashionNoticeBanner`, `FashionLoadingState`, `FashionMessageState`).
  - Refined all Android screens (`ListingScreens`, `AuthScreens`, `FavouritesScreen`, `OutfitScreens`, `SearchScreen`, `ComparisonScreen`, `SizeProfileScreen`, `ChecklistScreen`) for safe system-bar insets, 48dp touch targets, consistent loading/empty/error states, and uncluttered responsive navigation.
  - Verified full backend (`173/173` passed in `221.861s`, `check` and `makemigrations --check --dry-run` clean) and Android (`BUILD SUCCESSFUL in 1m 52s`, `86/86` unit tests across 26 suites, debug APK + lint clean).
- Human review: Pending


## Version 2.14 (Scope Reduction — FR-02, FR-07 & S-11 Removal — 2026-11-29)

- Updated by: Antigravity
- Affected slices: S-01 (`FR-01, FR-03`, `Under Review`); S-11 (`Removed` — FR-07 removed due to insufficient identifiable client evidence)
- Changes:
  - Removed FR-02, FR-07, and S-11 from active scope across `plan.md` (Version 2.0), `docs/requirements/PRD.md`, and `docs/architecture/architecture.md`.
  - Created `README.md` documenting backend/Android setup, environment variables, and test commands.
  - Verified backend (`173/173` tests OK, system check & migration check clean) and Android (`BUILD SUCCESSFUL`, unit tests, debug APK, and lint clean).
- Human review: Pending


## Version 2.15 (Live Integration & Physical Device Defect Fixes — 2026-11-29)

- Updated by: Antigravity
- Affected slices: S-01, S-02 (`Under Review`; live retailer source approval remains gated; physical-device acceptance pending)
- Changes:
  - Connected `discover_and_ingest_listings()` (`SerperClient` -> `validate_retailer_url` -> `SafeFetcher` -> `persist_extracted_listing`) into `execute_clothing_search()` with TTL caching, 4s budget, and approved-source enforcement.
  - Isolated `fixture.clothingfinder.invalid` demonstration fixtures from normal live endpoints (`DEMO_FIXTURES_ENABLED=False` default).
  - Completed `FR-02` / `FR-07` / `deterministic_mock` removal across backend and Android DTOs/UI/tests.
  - Refined `ListingListScreen` and `SearchScreen` for physical-device ergonomics and externalized `API_BASE_URL` in Gradle with `network_security_config.xml`.
- Human review: Pending
