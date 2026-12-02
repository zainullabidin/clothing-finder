# ADR-003: Local-First Access for Supported Offline Data and Deferred Favourite Removals

- **Status:** Accepted — approved by Abdullah and broader team (team approval reported by Abdullah on 8 November 2026)
- **Date:** 2026-11-08
- **Project:** Clothing Finder for Pakistan
- **Related drivers:** ASR-02, ASR-03, ASR-04; FR-09, FR-10, FR-11, FR-16; NFR-02; AC-10.3, AC-11.8; CON-03, CON-06, CON-07; OQ-06, OQ-07, OQ-09, OQ-10, OQ-12, OQ-20

## Context

Signed-in users must open locally retained favourites and previously loaded results offline (FR-10); **after logout, account-associated cached data must be inaccessible until reauthentication** (AC-10.3). New searches require internet. Offline favourite removals must immediately affect the local view, persist pending synchronization, retry when connectivity returns, and disclose repeated failures (FR-11). Conflicts across devices must follow the most-recent-user-action rule (AC-11.8). Account deletion must clear the specified local account data and session tokens (FR-16/CON-07).

## Options considered

1. **Online-first with opportunistic temporary cache:** simple for ordinary connected reads; cache eviction, logout handling and offline pending changes undermine NFR-02/FR-11.
2. **Local-first for explicitly supported offline functions (recommended):** retained local reads plus durable pending favourite removals and a synchronization responsibility; supports offline behaviour while introducing storage, isolation, replay, retries and conflict-design costs.
3. **Replicate most/all application data for full offline operation:** potentially supports more functions; creates unnecessary storage and synchronization complexity and would implicitly expand scope beyond FR-10.

## Decision

**Selected Option B.** Maintain purposeful local availability of saved favourites and previously loaded result snapshots for **signed-in** users. Record offline favourite removals durably, apply them immediately to the local favourites view, and attempt synchronization automatically upon reconnection; never report server-side success before confirmation. Repeated failures must show a notice and manual retry. The favourites responsibility owns user favourite membership/pending removals, while listing-derived facts remain the listing boundary's responsibility. A local-data responsibility may retain read snapshots without becoming an independent owner of retailer facts.

Logout **blocks access** to account-associated stored results/favourites until sign-in again; it **does not itself require deletion**. Account deletion clears local saved data, cached results, favourites and session tokens immediately upon completion. The technical sign-in/offline state, cache isolation, storage engine, conflict-ordering algorithm, retry/backoff settings, and remote authoritative-state design remain **unselected** and require human resolution before implementation.

## Rationale

This matches the offline functionality actually required without broadening to an offline search product. It distinguishes durable storage from transient cache and preserves the corrected PRD logout rule. Explicit owners are important for ADR-005's interface contracts.

## Consequences

- **Positive:** dependable stored-data access while offline/signed in; immediate local favourite removal; observable pending sync.
- **Negative:** additional local-state management and coordination of acknowledgment/retry/conflict handling.
- **Risk:** out-of-order cross-device events can violate 'most recent user action wins'; inadequate account isolation can disclose one user's stored data; partial deletion may leave protected data.
- **Revisit when:** team resolves OQ-06/07/09/10 or expands offline scope.

## Verification

Under a documented disconnected suite verify ≥99% successful opening of stored items/results **while still signed in** (NFR-02). Verify new search is refused offline; logout denies cached access until reauthentication, without claiming required deletion; account deletion clears required local artifacts. Verify that offline removal is visible immediately, survives restart, retries on reconnection, and correctly reports persistent failure. Test cross-device arrival order separately from user-action order; do not claim AC-11.8 met before an approved recency design is tested.

## AI-agent instruction derived from this ADR

> Use local-first reads only for PRD-supported offline content and only when access is authorized. After logout, deny access to account-associated cached favourites/results until reauthentication; do not automatically equate logout with deletion. Preserve offline favourite removals pending confirmed synchronization. Never invent conflict ordering, retry thresholds, local isolation, or storage technology.

## Approval record

- **Abdullah:** approved local-first Option B after the updated PRD logout correction, leaving implementation decisions open.
- **Broader team:** approved, as reported by Abdullah on 8 November 2026. **Accepted** applies to the described logical decision and stated conditions only; unresolved implementation details remain unapproved.
