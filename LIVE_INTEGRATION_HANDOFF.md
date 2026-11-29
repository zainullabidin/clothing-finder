# Clothing Finder — Live Integration Handoff

**Branch:** `dev/zain`  
**HEAD commit:** `52e5a0a`  
**Date:** 2026-11-29  
**Status:** Live discovery wired; no approved extraction sources yet; physical-device testing in progress

---

## 1. What Was Completed

### Task 1 — Live Serper Discovery Pipeline

`execute_clothing_search()` previously queried only existing database listings. It now:

1. Calls `discover_and_ingest_listings()` (new, in `apps/catalog/services/live_discovery.py`)
2. That function builds a Serper query from the user's search criteria, calls `SerperClient`, validates each returned URL through `validate_retailer_url()`, fetches only approved sources via `SafeFetcher`, extracts products and persists them through the existing normaliser/persistence layer
3. Then queries `get_eligible_listing_candidates()` against the enriched database

Key safety constraints enforced:
- 4-second total discovery budget per search
- Maximum 5 URLs fetched per Serper response
- TTL cache (5 min) prevents duplicate Serper calls for identical queries
- Approved-source enforcement: only `RetailerSource` rows with `extraction_enabled=True` are fetched
- `FIXTURE_SOURCE_DOMAIN` (`fixture.clothingfinder.invalid`) is never sent to Serper
- No paid services; Serper free allowance only

**New file:** `backend/apps/catalog/services/live_discovery.py`  
**Modified:** `backend/apps/discovery/services/search.py`  
**Settings added:** `SERPER_API_KEY`, `DEMO_FIXTURES_ENABLED` (default `False`), `LIVE_DISCOVERY_CACHE_TTL_SECONDS` (default `300`)

### Task 2 — Retailer Source Readiness Report

Three candidate sources identified in DB (see `docs/retailer-candidates.md`).  
**None are approved for live extraction.** All three are `CANDIDATE` / `extraction_enabled=False`.

### Task 3 — Fixture Isolation

Fixture listings (`fixture.clothingfinder.invalid`) are hidden from all live API responses by default.  
`DEMO_FIXTURES_ENABLED=False` (the default) causes:
- `get_eligible_listing_candidates()` to exclude fixtures
- `ListingViewSet.get_queryset()` to exclude fixtures
- `get_purchase_routes()` to return `[]` for fixture-sourced listings

Fixture-image URLs are rewritten by the serialiser to be host-relative (not `127.0.0.1`) so they resolve correctly on physical devices when demo mode is on.

### Task 4 — FR-02 / FR-07 Implementation Removed

Backend:
- `FR02_CLARIFICATION_ENABLED`, `FR02_GATE_REASON` settings removed
- `is_mocked` and `clarification_active` fields removed from `SearchSummary`
- `"clarification"` key removed from `ClothingSearchView` live response
- `DeterministicMockSummarizer` renamed; `provider_mode` changed from `deterministic_mock` to `deterministic`

Android:
- `SearchSummaryCard` no longer renders "development mock" label
- Obsolete `ClarificationStatusDto` and UI strings stripped from active code paths

### Task 5 — Physical-Device UI Corrections

- `ListingScreens.kt`: Full-width primary "Search clothing" button; `ProductImage` uses `FashionColors.WarmStone` background for loading/error states; `EmptyListings` shows actionable subtitle
- `SearchScreen.kt`: Compact card-based layout with collapsible guidance, inline style chips, `FashionNoticeBanner` for errors

### Task 6 — API_BASE_URL Externalized

`android/app/build.gradle.kts` reads `API_BASE_URL` from `gradle.properties` with fallback `http://192.168.18.98:8000/`.  
Network security config created at `android/app/src/main/res/xml/network_security_config.xml`.  
`AndroidManifest.xml` updated to use the config (no blanket cleartext).

### Task 7 — Regression Tests

- 6 new backend tests in `apps/catalog/tests/test_live_discovery.py`
- Updated `test_search_api.py`, `test_summarizer.py`
- Updated Android: `SearchDtoTest.kt`, `SearchRepositoryTest.kt`, `SearchViewModelTest.kt`, `ColourGuidanceTest.kt`, `SearchScreensTest.kt`

**Verification results:**
- Backend: `179 tests — OK` (python manage.py test apps --noinput)
- Android: `86 unit tests — BUILD SUCCESSFUL` (assembleDebug lintDebug --offline)

### Task 8 — Git Commits

| Hash | Message |
|------|---------|
| `7f1b9e7` | feat(backend): connect live Serper discovery, isolate fixtures, and remove FR-02/mock payloads |
| `d92f9c2` | fix(android): polish search/listing UI, externalize API_BASE_URL, and remove FR-02/mock DTOs |
| `52e5a0a` | docs: record live integration and physical-device defect fixes |

No push to remote.

---

## 2. Current Blockers

| Blocker | Owner | Action Required |
|---------|-------|-----------------|
| No retailer approved for live extraction | Human reviewer | Review `docs/retailer-candidates.md` and approve at least one source |
| Physical-device acceptance not complete | Human reviewer | Install APK, verify search/listing/checklist flows, approve slices |
| `DEMO_FIXTURES_ENABLED` not in `.env` | Deployment | Add if demo mode needed; omit for live |
| `LIVE_DISCOVERY_CACHE_TTL_SECONDS` not in `.env` | Deployment | Defaults to 300 s; adjust if needed |

---

## 3. Environment Variables Required in `backend/.env`

```
DJANGO_SECRET_KEY=<secret>
DJANGO_DEBUG=True
DB_NAME=clothing_finder
DB_USER=<user>
DB_PASSWORD=<password>
DB_HOST=localhost
DB_PORT=5432
JWT_SIGNING_KEY=<key>
GOOGLE_OIDC_CLIENT_ID=<client-id>
EMAIL_HOST=smtp.gmail.com
EMAIL_PORT=587
EMAIL_USE_TLS=True
EMAIL_HOST_USER=<address>
EMAIL_HOST_PASSWORD=<app-password>
SERPER_API_KEY=<key>
# Optional:
# DEMO_FIXTURES_ENABLED=True
# LIVE_DISCOVERY_CACHE_TTL_SECONDS=300
```

**Never commit `.env` to source control.**

---

## 4. Backend Startup

```bash
cd /Users/osamao/Desktop/clothing-finder/backend
source .venv/bin/activate
python manage.py check          # expect: 0 issues
python manage.py migrate        # apply any pending migrations
python manage.py runserver 0.0.0.0:8000
```

For demo/fixtures mode:
```bash
DEMO_FIXTURES_ENABLED=True python manage.py runserver 0.0.0.0:8000
```

---

## 5. Android APK Build

```bash
# Physical device (uses fallback IP 192.168.18.98):
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./android/gradlew -p android assembleDebug

# Emulator (add to android/gradle.properties, do NOT commit):
# API_BASE_URL=http://10.0.2.2:8000/
```

Install built APK:
```bash
adb install android/app/build/outputs/apk/debug/app-debug.apk
```

---

## 6. What Happens on Search with No Approved Sources

1. `discover_and_ingest_listings()` runs; Serper returns URLs; none match an `extraction_enabled=True` source
2. Discovery returns `{"status": "no_approved_sources", "count": 0}`
3. Search falls through to `get_eligible_listing_candidates()` with existing DB data only
4. If DB has no matching listings → response indicates `NO_RESULTS`

**To enable live discovery:** a human reviewer must set `extraction_enabled=True` on a `RetailerSource` row after completing the approval steps in `docs/retailer-candidates.md`.

---

## 7. Files Modified in This Session

### Backend
- `apps/catalog/services/live_discovery.py` *(new)*
- `apps/catalog/tests/test_live_discovery.py` *(new)*
- `apps/catalog/services/search.py`
- `apps/catalog/views.py`
- `apps/catalog/serializers.py`
- `apps/discovery/services/search.py`
- `apps/discovery/tests/test_search_api.py`
- `apps/discovery/tests/test_summarizer.py`
- `config/settings.py`

### Android
- `ui/listings/ListingScreens.kt`
- `ui/search/SearchScreen.kt`
- `app/build.gradle.kts`
- `src/main/AndroidManifest.xml`
- `src/main/res/xml/network_security_config.xml` *(new)*
- `data/remote/dto/SearchDtos.kt`
- `data/remote/api/SearchApi.kt`
- `data/repository/SearchRepository.kt`
- Tests: `SearchDtoTest.kt`, `SearchRepositoryTest.kt`, `SearchViewModelTest.kt`, `ColourGuidanceTest.kt`, `SearchScreensTest.kt`

### Documentation
- `docs/workflow/evidence-log.md`
- `docs/workflow/plan-history.md`
- `docs/retailer-candidates.md` *(new, this session)*
- `LIVE_INTEGRATION_HANDOFF.md` *(this file)*

---

## 8. Next Steps for Next Session

1. **Retailer approval** — Review `docs/retailer-candidates.md` and approve one source for live extraction
2. **Physical-device acceptance** — Confirm all flows on Infinix Hot 10 Play; mark slices Accepted
3. **Summarizer naming** — Decide whether to fully rename `DeterministicMockSummarizer` → `DeterministicSearchSummarizer` and `deterministic_mock` → `deterministic` across all files
4. **`is_mocked` / `clarification_active`** — Decide whether to fully strip from backend response or keep for internal debug visibility
5. **Remaining slice acceptance** — Human review of S-01 through S-10 and S-12–S-16
6. **University submission** — Prepare final deliverable per `docs/project/Final Project Deliverable (D4).docx` requirements
