# ADR-002: Centralize Clothing Retrieval and Freshness Responsibility

- **Status:** Accepted — approved by Abdullah and broader team (team approval reported by Abdullah on 8 November 2026)
- **Date:** 2026-11-08
- **Project:** Clothing Finder for Pakistan
- **Related drivers:** ASR-01, ASR-05 (supporting ASR-02); NFR-01, NFR-04; FR-01, FR-04, FR-12, FR-13; CON-03; OQ-03, OQ-04, OQ-14

## Context

New clothing searches require the internet. NFR-01 calls for at least 95% of searches to complete within five seconds under normal internet conditions, including selected external retrieval. NFR-04 calls for a **refresh attempt on 100% of eligible online listing-detail views** when the listing's **last successful source check is more than 24 hours old**. External sources may be slow, unavailable or stale. A check attempt is not proof of refreshed data, accurate price or current stock (FR-12/13).

## Options considered

1. **Each feature retrieves external data directly:** low initial interface cost; duplicates requests and rules, creates inconsistent freshness/error behaviour.
2. **Shared logical listing-retrieval and freshness boundary (recommended):** one owner for retrieval orchestration, source metadata, last-successful-check tracking and refresh-attempt observability; introduces an interface and could become a performance bottleneck if implemented poorly.
3. **Independently maintained pre-collected central catalog:** may speed local catalog queries; requires separate ingestion/retention infrastructure, permissions and freshness operations, without guaranteeing current stock.

## Decision

**Selected Option B.** Features that need retailer-derived listing details use a shared logical listing-retrieval boundary instead of each retrieving source information independently. It owns source attribution, handling of unavailable/conflicting fields, last successful source-check tracking, whether a qualifying online detail view needs refresh, and truthful reporting of retrieval/refresh outcomes. The team may later evaluate parallel retrieval, suitable caching, timeouts or capacity improvements **without selecting any now**. Preserve eligibility (working image plus actionable purchase link or identifiable store), explicit price currency, missing-data indicators, and stock statuses as specified in FR-04/12.

### Phase 01 implementation amendment — 26 November 2026

The project owner approved the following implementation direction without changing the centralized logical ownership decision:

- Serper.dev is the discovery provider. Requests use Pakistan geographic targeting (`gl=pk`) and may include an optional user-selected city location.
- Python processes discovered URLs and extracts only product information and image references that are actually available.
- Relevant Pakistani clothing retailers are in discovery scope, but each retailer's permission, access feasibility and field completeness remain validation gates.
- An eligible online detail view with no `last_successful_source_check_at` triggers a refresh attempt.
- A failed refresh does not advance `last_successful_source_check_at`.

At the Phase 01-A amendment, extraction libraries and limits remained unresolved; the later Phase 01-C amendment below resolves the common defaults. Per-retailer permission/access and source-specific exceptions remain gated. No amendment authorizes direct retailer retrieval from Search, Comparison, Favourites or Outfit responsibilities.

### Phase 01-B operating amendment — 26 November 2026

- Use only Serper's free allowance. Paid credits, automatic upgrades and paid usage require explicit project-owner approval.
- Keep Serper credentials server-side and report usage/remaining allowance where available.
- Codex must identify and propose a small representative Pakistani clothing-retailer sample, including domains, discovery evidence, access status, extraction feasibility and limitations.
- Human approval is required before live extraction from the proposed retailers.
- Access restrictions must not be bypassed. Restricted, blocked or unsupported sources remain explicit outcomes.

### Phase 01-C approved implementation defaults — 26 November 2026

- SAPPHIRE, Outfitters and Khaadi are approved validation candidates; they are not authorized extraction targets until separate live-validation approval is granted.
- Use `httpx` and `beautifulsoup4`, preferring JSON-LD, then product/Open Graph metadata, then semantic HTML. Do not add browser automation initially.
- Restrict targets to validated HTTPS port 443 URLs, revalidate every redirect for SSRF, follow at most three redirects, cap responses at 2 MiB and preserve the approved bounded concurrency and truthful failure rules.
- Listing API `page_size` defaults to 20 and is capped at 20. Initial Serper discovery uses `num=10`, `page=1`; these are independent pagination layers.
- The approved 10-second per-URL worker ceiling and two transient retries apply to controlled worker retrieval. The user-facing synchronous retrieval budget is four seconds with no synchronous retry, preserving one second of the NFR-01 end-to-end target for application processing. Partial/cached results must remain truthful, and compliance still requires measurement.
- S-02 owns `last_successful_source_check_at`, source-check attempt metadata and the shared contract only. S-03 owns the missing/older-than-24-hours detail-view trigger and refresh orchestration.

**Important:** The PRD's 24-hour rule is **view-triggered**, not a universal background job that automatically refreshes all products every 24 hours.

## Rationale

A shared responsibility makes NFR-01 timing and NFR-04 attempt coverage easier to measure and prevents search, comparison and favourites from diverging in their interpretation of source data. It cannot eliminate external-source failure or guarantee the numeric NFRs without tests.

## Consequences

- **Positive:** consistent listing eligibility, source/freshness handling and failure feedback; less duplicate retrieval logic.
- **Negative:** interface design/coordination overhead and potential contention at a shared boundary.
- **Risk:** slow/failed third-party responses and incorrect timestamps can affect searches/freshness; a refresh attempt does not verify stock.
- **Revisit when:** NFR-01 testing or approved source capabilities show the approach needs adaptation.

## Verification

Time a documented sample of searches including external retrieval; evaluate ≥95% within 5 seconds (NFR-01). For detail views with successful-check timestamps both below and above 24 hours, assert refresh-attempt coverage on all *eligible online* views older than 24 hours (NFR-04); check that failed attempts do not advance the last-successful-check timestamp or imply fresh stock. Verify source failures, missing values, conflicts, and inclusion/exclusion rules (FR-04/12/13). Actual NFR compliance is not yet tested.

## AI-agent instruction derived from this ADR

> Route external clothing retrieval through the shared logical listing boundary using the approved Phase 01-C dependencies, validation limits and budgets. Keep Serper credentials server-side and stay within the free allowance. Treat SAPPHIRE, Outfitters and Khaadi as validation candidates only until separate live-extraction approval. Never bypass access restrictions or duplicate retailer retrieval inside comparison, favourites or outfits. S-02 provides source-check metadata/contracts; S-03 owns freshness triggers and orchestration. Do not equate attempted refresh with success or verified stock.

## Approval record

- **Abdullah:** approved Option B with capacity for later performance optimization, the precise view-triggered 24-hour rule and explicit uncertainty handling.
- **Broader team:** approved, as reported by Abdullah on 8 November 2026. **Accepted** applies to the described logical decision and stated conditions only; unresolved implementation details remain unapproved.
- **Project owner, Phase 01-B (26 November 2026):** approved free-allowance-only Serper usage, server-side credentials, usage reporting where available and a human-approved representative retailer sample before live extraction.
- **Project owner, Phase 01-C (26 November 2026):** approved the three validation candidates and all S-02 defaults, including the reconciled pagination, synchronous NFR-01 budget and S-02/S-03 boundary.
