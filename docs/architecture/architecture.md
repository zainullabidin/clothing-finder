# Clothing Finder for Pakistan — Architecture Context

**Document:** `architecture.md`
**Version:** Draft 1.2 — Role 04 review with reported team approvals (final architecture review pending)
**Prepared for:** Deliverable 3, Role 03
**Original date:** 8 November 2026
**Role 04 documentation update:** 11 November 2026
**Status:** Consolidates the five Accepted logical ADRs and Role 01's approved ASR set. Detailed module subdivisions and implementation choices remain provisional where noted.

**Phase 01-A reconciliation (26 Nov 2026):** The project owner approved PostgreSQL; Serper.dev discovery with `gl=pk` and optional city targeting; Python processing of discovered retailer URLs; missing-timestamp refresh attempts; AI-assisted summarization within S-01; and the S-04 email/password, Google OAuth 2.0/OIDC, recovery, guest, backend-authorization, safe-linking and isolation capabilities. These implementation decisions preserve the five accepted logical ADRs and do not resolve unrelated open questions.

> **Validation status note (11 Nov 2026):** The team coordinator has confirmed in this project chat that the TA approved the revised PRD, including FR-17–FR-19. The supplied PRD file still contains older “pending validation” wording. This architecture records the later confirmation without silently changing the uploaded requirements baseline or claiming independently inspected TA records.

## 1. System overview

Clothing Finder for Pakistan is a mobile-focused clothing discovery and outfit-planning product for shoppers in Pakistan. Users can browse clothing listings, search online, manually assemble and customize outfits, access purchase links or known physical-store locations, and revisit saved choices. The product scope is clothing only; shoes and accessories are excluded.

Manual outfit creation is the primary path. Optional complete-outfit suggestions and AI-assisted style clarification remain conditional on the client-evidence gates recorded in the PRD (FR-02, FR-07; OQ-01/OQ-02). The system does not complete purchases or guarantee stock availability.

The architecture is a **modular logical architecture** (ADR-001). It describes responsibilities and contracts, not physical deployment units. Components may ultimately be implemented within one application or another suitable arrangement; no deployment topology is approved.

### Architectural scope

**In scope**
- Public clothing browsing and online search.
- Shared retrieval of retailer-derived listing facts and freshness handling.
- Manual outfit composition and optional suggestion behavior subject to PRD evidence status.
- Authenticated favourites and supported offline access.
- Currency conversion and budget evaluation.
- Comparison of up to three clothing items (FR-17).
- Personal size preferences for tops, bottoms and one-piece clothing (FR-18).
- Purchased/Not Purchased checklist for the current outfit (FR-19).
- Inaccurate-listing reporting (FR-15).
- Shared account/session policy and coordinated local deletion.

**Out of scope**
- Shoes and accessories.
- New searches while offline.
- Guaranteed real-time stock verification or in-app checkout/payment.
- A guarantee that purchase links or map services work offline.
- Unapproved outfit sharing, saved outfit collections, or calendar organization.
- Any fixed retailer allowlist, unrestricted extraction permission, currency provider, dedicated mapping integration, or report-delivery provider. Serper.dev is the approved SERP discovery provider and Python is the approved processing language for discovered URLs, but this does not approve access to every retailer, select an extraction library or guarantee field completeness.

## 2. Architectural goals and drivers

The architecture must:
1. Keep the system understandable and reviewable for a four-member student team and a future AI coding agent.
2. Centralize listing retrieval and freshness rules so features do not independently interpret retailer data (ADR-002).
3. support the explicitly bounded signed-in offline experience without implying offline search (ADR-003).
4. Enforce account authorization at the responsibility that owns each protected operation, while retaining guest browsing (ADR-004).
5. Preserve clear logical data ownership and explicit interfaces between responsibilities (ADR-005).
6. Keep the new FR-17–FR-19 capabilities separate in meaning and ownership: comparison selection, size preferences, outfit membership, and checklist status are not interchangeable data.
7. Make uncertainty visible: missing fields, unknown stock, failed refreshes, incomplete currency conversion and pending synchronization must not be presented as success or certainty.
8. Avoid additional technology and deployment commitments until the team has evaluated alternatives and recorded decisions; preserve the recorded D4/Phase 01 selections.

## 3. Architecture-significant requirements (ASRs)

The following seven ASRs were approved by Role 01. They are retained as architectural drivers rather than reclassified here.

| ASR | Source / linked requirements | Architectural significance and concern |
|---|---|---|
| **ASR-01 — Search performance and external retrieval** | NFR-01; FR-01, FR-04; OQ-03/OQ-04/OQ-14 | External retrieval is part of the measured search duration. A shared retrieval boundary must support timing, failure handling and later performance evaluation without assuming a provider or retrieval technology. |
| **ASR-02 — Offline access** | NFR-02; FR-10/FR-11; CON-03; AC-10.3 | Signed-in users must open saved favourites and previously loaded results offline. New searches remain online-only. Logout blocks access to account-associated cached data until reauthentication. Local retention, access isolation and offline state need clear ownership. |
| **ASR-03 — Synchronization and conflicts** | FR-11; AC-11.8; OQ-09/OQ-10/OQ-20 | Offline favourite removals must be immediately visible locally, durably pending, synchronized after reconnection and truthfully acknowledged. Cross-device conflict handling must satisfy most-recent-user-action semantics; the ordering algorithm and retry policy remain open. |
| **ASR-04 — Security and deletion** | FR-09/FR-10/FR-11/FR-15/FR-16; CON-07; OQ-06/OQ-07/OQ-08 | Guest browsing coexists with authenticated writes and account-associated offline data. Authorization cannot be UI-only. Logout access blocking and completed account-deletion clearing require coordinated enforcement. Remote deletion/retention is not specified. |
| **ASR-05 — Data freshness** | NFR-04; FR-12/FR-13; OQ-03/OQ-04/OQ-14 | Every eligible online detail view with a last successful source check older than 24 hours must trigger a refresh attempt. Attempt is not proof of success, correctness or current stock. Timestamp provenance and missing-timestamp behavior remain open. |
| **ASR-06 — Currency and budget correctness** | FR-14; CON-04; OQ-05 | PKR totals and budget classifications are valid only when all required source prices are usable and all required conversions succeed. Provider, rate date, rounding, fallback and caching are undecided. |
| **ASR-07 — Accessibility** | NFR-03; applicable user-facing FRs; OQ-13 | The entire user-facing experience must target WCAG 2.2 Level AA. Accessibility is a cross-cutting constraint on UI components, interaction contracts and verification, not a standalone screen/module. |

### Measurable quality targets

- **NFR-01:** At least 95% of searches complete within 5 seconds under normal internet conditions, including selected external retrieval. Test profile and sample size remain open.
- **NFR-02:** At least 99% of attempts in a defined repeated-test suite successfully open saved items and previously loaded results while offline and signed in. Test denominator and profile remain open.
- **NFR-03:** Target WCAG 2.2 Level AA. No conformance claim is made until a documented review is performed.
- **NFR-04:** 100% refresh-attempt coverage for eligible online listing-detail views when last successful source check is more than 24 hours old. This is view-triggered, not a blanket recurring background refresh job.

## 4. Selected architectural style

**Selected: Modular logical architecture with explicit responsibility boundaries and interfaces.**
**Decision record:** [ADR-001](ADRs/ADR-001-architecture-style.md), refined by [ADR-002](ADRs/ADR-002-external-retrieval-and-freshness.md) through [ADR-005](ADRs/ADR-005-module-interfaces-and-data-ownership.md).

The team considered:
- **Primarily layered architecture:** familiar and straightforward, but technical layers alone may obscure feature ownership and cross-feature data responsibilities.
- **Modular logical architecture:** chosen because it makes capabilities, data ownership and interfaces reviewable while avoiding premature runtime/deployment decisions.
- **Microservices:** not selected because independent deployment/scaling is not justified by the known project scope and would add operational and network-consistency costs.

This decision does **not** mandate internal layering, microservices, a repository pattern, a blackboard, a universal event bus, or any other communication pattern. Exact module boundaries remain refinable only through human review and consistency with the accepted ADRs.

## 5. Logical components and responsibilities

The following responsibility areas express the current candidate architecture. The logical responsibility split and ownership rules follow accepted ADRs; detailed subdivisions marked **provisional** are not a commitment to separate physical modules, services, packages or databases.

| Logical responsibility | Main responsibilities | Key requirements | Boundary / must not do |
|---|---|---|---|
| **Mobile User Interface** | Present search, listing, outfit, favourite, comparison, size, checklist, account and report interactions; communicate loading, missing, stale, offline and error states. | All user-facing FRs; NFR-03 | Must not be the sole enforcement point for authorization or independently retrieve retailer data. |
| **Search & Discovery** | Capture search criteria, coordinate search requests, support approved AI-assisted summarization, and present eligible results and closest alternatives without silently changing criteria. | FR-01/FR-03; NFR-01 | Uses Listings & Retrieval for source-derived facts; does not directly call retailer sources. FR-02 clarification retains its client-evidence condition. |
| **Listings & Retrieval** | Own retailer-derived listing facts, provenance, retrieval orchestration, field conflicts/missing values, last successful source-check metadata, detail-view freshness evaluation and refresh-attempt outcomes. | FR-04/FR-12/FR-13; NFR-01/NFR-04 | Sole logical boundary for external clothing retrieval. A refresh attempt is not a verified stock state. |
| **Outfit Management** | Own current outfit composition; add, remove and replace clothing items; preserve user control; provide outfit item context to dependent responsibilities. | FR-05/FR-06/FR-07 | Checklist status must never mutate outfit membership. Optional suggestions remain subject to PRD client-evidence status. |
| **Favourites & Sync** | Own favourite membership and pending offline removals; provide favourite operations; apply local removal immediately; attempt synchronization after reconnection; report confirmed or failed outcomes. | FR-09/FR-10/FR-11; NFR-02; AC-11.8 | Does not own retailer facts. Must not claim server success before confirmation. Conflict algorithm and retry/backoff values remain open. |
| **Account & Security** | Manage email/password registration/login, Google OAuth 2.0/OIDC sign-in, email password recovery, shared authentication/session state, safe account linking, account isolation, logout coordination and account-deletion orchestration. | FR-09/FR-10/FR-15/FR-16 | Protected operations are also authorized by their owning responsibilities. Exact token, recovery, OAuth-client and linking-verification mechanisms remain gated; no remote/backup deletion guarantee. |
| **Local Data** | Retain and retrieve the PRD-supported local snapshots and account-associated data needed for offline reads and pending local changes; coordinate access restrictions and clearing with data owners/security. | FR-10/FR-11/FR-16; NFR-02 | Supporting responsibility, not an independent owner of retailer-derived facts. Storage engine and isolation implementation are undecided. |
| **Currency & Budget** | Obtain exchange-rate information through an external boundary; convert usable source prices to PKR; calculate totals/classification only when all required values and conversions succeed. | FR-14; ASR-06 | Must not invent rates, silently assume currency, or classify incomplete totals. Rate provider, freshness, rounding, fallback and caching remain open. |
| **Comparison** *(provisional responsibility)* | Manage up to three selected eligible clothing items; request listing details through Listings & Retrieval; present the same requested comparison fields and explicit missing-value markers. | FR-17; OQ-21 | Does not retrieve retailer facts directly. Persistence, replacement/removal and authentication policy remain open. |
| **Size Preferences** *(provisional responsibility)* | Maintain user preferences for tops, bottoms and one-piece clothing; present preferences distinctly from retailer-reported sizes. | FR-18; OQ-22/OQ-23 | Must not overwrite or reinterpret retailer size availability. Authentication, retention, category mapping and notation remain open. |
| **Shopping Checklist** *(provisional responsibility)* | Track Purchased/Not Purchased status for each item in the current outfit and derive the purchased count. | FR-19; OQ-24 | Checklist status is separate from outfit membership and is not proof of an external purchase. Initial status and persistence/lifecycle remain open. |
| **Reporting** *(provisional responsibility)* | Accept an authenticated request to report inaccurate listing information and communicate truthful submission status. | FR-15; OQ-08 | Recipient, review/forwarding workflow and confirmation semantics remain open. |

### Component boundary rules

1. Retailer-derived listing facts and retrieval are owned by Listings & Retrieval. Search, Comparison, Favourites and Outfits consume listing views through its interface (ADR-002/005).
2. No feature other than Favourites & Sync changes favourite membership or pending-removal state.
3. Account & Security provides shared session/access context, but each data/feature owner authorizes its own protected operations. A UI login check is insufficient (ADR-004).
4. Local Data supports authorized offline reads; it does not become the source of truth for retailer facts.
5. Outfit Management owns outfit item membership. Shopping Checklist owns purchase-status values; checklist updates do not change composition (FR-19).
6. Comparison selection, personal size preferences, retailer sizes, outfit membership and checklist status remain semantically distinct (ADR-005).
7. Currency & Budget is the sole logical owner of conversion and budget evaluation; incomplete conversion must not produce a valid PKR total/classification.
8. All UI-facing components must support the WCAG 2.2 AA target.

### Logical responsibilities are not mandatory physical folders (F-01)

The component table above defines **logical responsibilities and data ownership**, not a required one-folder-per-component, one-package-per-feature, or one-service-per-component physical layout. A future AI-generated directory tree may group multiple logical responsibilities in a simpler physical organization **if** their owners, boundaries, protection and traceability remain independently explainable and enforceable. Conversely, representing a provisional responsibility as a named conceptual folder does not approve an independent deployable service or a permanent implementation module. The team must review proposed physical decomposition when technology and repository organization are actually selected (ADR-001/ADR-005).

## 6. Interfaces and interactions

Interfaces below are **logical operations**, not selected API endpoints, method signatures, message formats, protocols or transport technologies.

| Provider responsibility | Logical operations / information exposed | Consumers |
|---|---|---|
| Listings & Retrieval | Search/retrieve eligible listings; retrieve listing details; expose source/provenance, available fields, last-successful-check metadata, freshness/refresh-attempt outcome and explicit unknown/missing values. | Search & Discovery, Outfit Management, Favourites & Sync, Comparison |
| Outfit Management | Create/read/update current outfit; add/remove/replace item membership; expose current item membership. | UI, Shopping Checklist, Currency & Budget |
| Favourites & Sync | Save/remove/list favourites; expose pending-removal state; request/observe sync attempt and confirmed outcome. | UI, Account & Security, Local Data |
| Account & Security | Sign-in/session state and access context; authorize/coordinate logout; coordinate completed account deletion with relevant owners. | All protected responsibilities and Local Data |
| Local Data | Retain/read supported local snapshots and pending local changes subject to account access; clear required local data on completed deletion. | Listings & Retrieval, Favourites & Sync, Account & Security |
| Currency & Budget | Convert source-currency amounts to PKR; provide conversion status and budget evaluation only when complete inputs are usable. | UI, Outfit Management |
| Comparison | Add/remove/replace selected items; retrieve comparison view for up to three items with missing fields marked. | UI; Listings & Retrieval as data provider |
| Size Preferences | Read/update top, bottom and one-piece preference entries. | UI |
| Shopping Checklist | Read/update per-current-outfit item purchase status; return derived purchased count. | UI, Outfit Management |
| Reporting | Submit an authenticated inaccurate-listing report and return a truthful outcome. | UI, Account & Security context |

### Key interaction flows

**Online search**
1. UI sends user-selected criteria to Search & Discovery.
2. Search & Discovery requests source-derived listing information from Listings & Retrieval.
3. Listings & Retrieval performs retrieval through its external-source boundary and applies listing eligibility/uncertainty rules.
4. Search & Discovery presents eligible results and labelled closest alternatives as applicable.
5. Search timing includes the external retrieval covered by NFR-01.

**Listing detail freshness**
1. UI requests listing details through Listings & Retrieval.
2. For an eligible online detail view whose last successful source check is more than 24 hours old, Listings & Retrieval initiates a refresh attempt.
3. It reports attempt/success/failure truthfully; a failed attempt does not advance the last-successful-check timestamp or prove stock.
4. No blanket recurring refresh job is implied.

**Offline favourite removal**
1. A signed-in user removes a favourite while offline.
2. Favourites & Sync immediately updates the local view and durably records the pending removal through Local Data.
3. On reconnection, Favourites & Sync attempts synchronization.
4. It reports server-side success only after confirmation; repeated failure is disclosed and manual retry is available.
5. Cross-device conflict resolution must eventually preserve the most-recent-user-action rule (AC-11.8), but its algorithm is unresolved.

**Logout and account deletion**
- Logout ends the session and blocks access to account-associated cached favourites/results until reauthentication. Logout alone does not require erasure.
- On completed account deletion, Account & Security coordinates the immediate clearing of specified local saved data, cached results, favourites and session tokens.
- No claim is made about remote retailer data, remote account deletion, backups or third-party retention beyond approved requirements.

**Current outfit and checklist**
- Outfit Management owns the current outfit's item membership.
- Shopping Checklist reads the current membership and stores/updates the user's Purchased/Not Purchased status.
- A status change updates the purchased count but never adds, removes or replaces an outfit item.

## 7. External systems and integration boundaries

| External system / boundary | Purpose | Owning logical responsibility | Status / unresolved items |
|---|---|---|---|
| Clothing listing discovery / retailer sources | Discover and retrieve clothing listings, details, prices, image references, source metadata and purchase routes. | Listings & Retrieval | Serper.dev is approved with Pakistan targeting (`gl=pk`) and optional city-level targeting. Python processes discovered URLs for relevant Pakistani clothing retailers. Retailer permission, access feasibility, extraction library/contracts, product-field availability, cost and performance remain per-source validation gates. |
| Currency-rate service | Supply exchange rates for conversion to PKR. | Currency & Budget | Provider, rate date/freshness, rounding, fallback and caching remain open (OQ-05). |
| Google identity service and email account access | Google Sign-in via OAuth 2.0/OIDC plus application email/password registration, login and recovery. | Account & Security | Capabilities are approved. OAuth client configuration, token/session lifecycle, email delivery, recovery limits, verified linking and isolation mechanisms require security review. |
| Report recipient/review workflow | Receive or process inaccurate-listing reports. | Reporting | Recipient and workflow remain open (OQ-08). |
| External purchase pages and Google Maps link | Open available purchase URLs and, when a usable physical-store location is provided, allow the user to open an **external Google Maps link on their own mobile device**. | UI uses route/location information supplied by Listings & Retrieval | No dedicated Google Maps API or embedded mapping component is required for this user-approved link behavior. External destinations may need internet; no stock verification is implied. FR-12, CON-06. |

## 8. Logical data responsibilities

The following table records logical ownership, not a database schema, persistence technology, physical data store, or final retention policy.

| Data / operation | Logical owner | Important rule |
|---|---|---|
| Retailer-derived listing facts, provenance, last successful source check | Listings & Retrieval | Consumers access through its contract; do not duplicate retailer retrieval. |
| Favourite membership and pending offline removals | Favourites & Sync | Only this owner changes favourite state. |
| Persisted local listing snapshots | Local Data, coordinated with Listings & Retrieval and Account & Security | Supports authorized offline reads; does not overwrite retailer facts. |
| Session state, logout and deletion coordination | Account & Security | Feature owners still authorize protected operations. |
| Current outfit item membership | Outfit Management | Separate from checklist status. |
| Checklist statuses and purchased count | Shopping Checklist *(provisional)* | Count derives from current user-recorded statuses; lifecycle/persistence OQ-24 open. |
| Comparison selection (maximum three) | Comparison *(provisional)* | Uses Listings & Retrieval; persistence/authentication OQ-21 open. |
| Preferred tops/bottoms/one-piece sizes | Size Preferences *(provisional)* | Separate from retailer sizes; auth/retention/mapping OQ-22/OQ-23 open. |
| Currency conversion and budget evaluation | Currency & Budget | No valid total/classification unless every required price and conversion is usable. |
| Inaccurate listing reports | Reporting *(provisional)* | Auth required; recipient/workflow OQ-08 open. |

## 9. Architectural constraints and invariants

- **Product scope:** Pakistan-focused clothing discovery; shoes and accessories excluded (CON-01/CON-02).
- **Network:** new searches require internet. Offline support is limited to saved favourites and previously loaded results while signed in (CON-03).
- **Logout:** account-associated cached favourites/results are inaccessible after logout until reauthentication. Logout is not equivalent to account deletion (AC-10.3; ADR-003/004).
- **Deletion:** completed account deletion immediately clears specified local saved data, cached results, favourites and session tokens. Remote deletion and backup retention are not guaranteed or specified (FR-16; CON-07).
- **Listing eligibility:** displayable image plus at least one usable purchase route (actionable online link or identifiable physical store location). Missing non-mandatory fields are shown as missing, not invented (FR-04).
- **Stock truthfulness:** unknown stock is `NA`; a purchase route or last-updated date is not proof of stock (FR-12/FR-13).
- **Freshness:** only qualifying eligible online detail views trigger the >24-hour refresh attempt. Attempt is not success; no blanket scheduled refresh (NFR-04; ADR-002).
- **Currency:** source currency must be explicit. PKR totals and budget classification require usable prices and successful conversions for all required items (FR-14).
- **Comparison:** no more than three eligible clothing items; missing comparison fields remain visible (FR-17).
- **Sizes:** preferences for tops, bottoms and one-piece clothing are distinct from retailer-provided sizes (FR-18).
- **Checklist:** Purchased/Not Purchased status and purchased count do not change current outfit composition and do not certify a transaction (FR-19).
- **Accessibility:** user-facing experience targets WCAG 2.2 AA (NFR-03).
- **Approved D4/Phase 01 technology baseline:** Android with Kotlin/Jetpack Compose; Django REST Framework; PostgreSQL; Room; WorkManager; locally hosted demonstration backend; Serper.dev discovery; and Google OAuth 2.0/OIDC for Google Sign-in. Python processes discovered retailer URLs. These choices do not alter the logical ADR ownership model. Extraction library, per-retailer permission, detailed protocols, token policies, currency policy and deployment topology beyond the local demonstration remain gated. External Google Maps remains a link, not an embedded integration.
- **Traceability:** retain PRD requirement IDs and ADR references. Do not invent missing historical IDs or client approvals.

## 10. Unresolved decisions and implementation gates

These are intentionally open. Deferral is not permission for an AI coding agent to choose.

| Open item | Traceability | What requires human decision/evidence |
|---|---|---|
| Retailer access permissions, extraction feasibility and stock verification | OQ-03/OQ-04; ASR-01/05 | Serper.dev/Python direction is approved; each discovered retailer still requires permission/feasibility and field-capability validation. |
| Search/freshness measurement profile | OQ-14; NFR-01/NFR-04 | Hardware/network/source profile, sample size, refresh-attempt logging and missing-timestamp handling. |
| Offline test profile | OQ-12; NFR-02 | Device, stored-data fixture, denominator and signed-in/offline preconditions. |
| Sync conflict ordering and retries | OQ-09/OQ-10/OQ-20; AC-11.8; ASR-03 | How to preserve most-recent-user-action ordering across devices, plus retry/backoff thresholds and out-of-order verification. |
| Account security/privacy/deletion | OQ-06/OQ-07; ASR-04 | Email/password, Google OIDC, recovery, safe linking and isolation are required; exact token lifecycle, linking verification, shared-device/cache isolation, offline signed-in state, remote deletion/retention and backup policy remain open. |
| Report workflow | OQ-08; FR-15 | Recipient, review/forwarding process and truthful submission confirmation. |
| Currency policy | OQ-05; ASR-06 | API/provider, rate date/freshness, rounding, fallback and whether/how to cache rates. |
| Accessibility evaluation | OQ-13; ASR-07 | Documented WCAG 2.2 AA evaluation plan and evidence. |
| Comparison lifecycle | OQ-21; FR-17 | Selection persistence, replacement/removal and authentication policy. |
| Size profile lifecycle and mapping | OQ-22/OQ-23; FR-18 | Authentication, retention, isolation, synchronization, category and notation mapping. |
| Checklist lifecycle | OQ-24; FR-19 | Initial status, outfit replacement/removal behavior, session/offline persistence. |
| Optional feature evidence and AI design | OQ-01/OQ-02; FR-02/FR-07 | Identifiable client evidence remains required for AI-assisted clarification and refined optional complete suggestions. AI summarization is in scope, but provider, privacy and exact output contract require supporting design. |
| PRD validation wording | PRD header/validation note; Role 02 handover; Role 04 confirmation | Team coordinator confirmed TA approval on 11 Nov 2026; supplied PRD retains older pending wording. Preserve source-file discrepancy until the team updates its authoritative PRD copy. |

### Explicitly retained discussion status

- **Currency-rate caching:** undecided. ADR-005 confirms it was suggested but not approved.
- **Account deletion while offline:** discussion only; no offline deletion strategy selected.
- **Synchronization conflict algorithm:** discussion only; no timestamp/server-order/version/manual-resolution approach selected.
- **Top SERP results:** Serper.dev is approved for discovery using `gl=pk` and optional city targeting. Python processes discovered retailer URLs, but technical feasibility, retailer permission, field completeness, data quality, cost and NFR-01 performance remain unvalidated per source.
- **Missing timestamps:** an eligible online detail view with no `last_successful_source_check_at` triggers a refresh attempt. Failed attempts do not advance the successful timestamp.
- **External Google Maps:** the user clarified on 11 Nov 2026 that the app only needs a link opening Google Maps on the user's mobile device; no dedicated Maps API or in-app map is required.

## 11. Architecture verification plan

The architecture is a design baseline, not evidence that NFRs are already met. Verification should include:

| Verification focus | Expected evidence |
|---|---|
| Search performance (ASR-01/NFR-01) | Timed sample including external retrieval; at least 95% complete within 5 seconds under a documented normal-network profile. |
| Offline reliability (ASR-02/NFR-02) | Repeated offline opens of saved favourites and previously loaded results while signed in; at least 99% success under a documented test profile. |
| Sync (ASR-03) | Offline removal is immediately visible and durable; reconnect attempts sync; success only after server confirmation; multi-device out-of-order tests address AC-11.8. |
| Security/deletion (ASR-04) | Guest browsing works; protected writes are denied without auth; logout blocks cached account data; reauthentication restores authorized access; completed deletion clears required local data/tokens. |
| Freshness (ASR-05/NFR-04) | All eligible online detail views older than 24 hours trigger an attempt; failed attempts do not advance last-successful-check or imply current stock. |
| Currency/budget (ASR-06) | Incomplete prices or failed conversions prevent PKR total/budget classification; explicit source currencies and rate metadata are handled. |
| Accessibility (ASR-07/NFR-03) | Documented WCAG 2.2 AA review across relevant screens and interactions. |
| FR-17–FR-19 invariants | Comparison capped at three with missing fields; size preferences remain distinct from retailer sizes; checklist updates do not change outfit membership. |
| Architecture conformance | Proposed project structure is reviewed against this document and all accepted ADRs; no additional AI-generated framework, database, provider, protocol or deployment choice is accepted without human approval. |

## 12. ADR references

All five records are **Accepted** according to the Role 02 handover's report of broader team approval on 8 November 2026. Acceptance applies only to the logical decisions and conditions written in each ADR, not to unresolved implementation details.

- [ADR-001 — Modular Logical Architecture](ADRs/ADR-001-architecture-style.md)
- [ADR-002 — Centralized Listing Retrieval and Freshness](ADRs/ADR-002-external-retrieval-and-freshness.md)
- [ADR-003 — Local-First Supported Offline Access and Deferred Favourite Removals](ADRs/ADR-003-offline-storage-and-sync.md)
- [ADR-004 — Shared Logical Security Boundary and Module-Level Authorization](ADRs/ADR-004-authentication-and-account-deletion.md)
- [ADR-005 — Explicit Module Contracts and Logical Data Ownership](ADRs/ADR-005-module-interfaces-and-data-ownership.md)

## 13. Diagram

See the [SVG diagram](diagrams/architecture-diagram.svg) and [PNG diagram](diagrams/architecture-diagram.png). No Graphviz DOT source is present in the repository. This **team-authorized documentation correction (F-02)** uses a **deliberately abbreviated interaction view**. Every arrow shown is a documented logical route, not direct database access, an API signature, a runtime dependency, or a communication protocol. **Arrows omitted for clarity do not prohibit documented interactions.** For the full authoritative logical interface/consumer relationships, use Section 6 and the dependency rules in `AGENTS.md` Section 4A; where a connection appears inconsistent, written boundaries govern and the agent must flag the conflict. The diagram does not imply physical deployment or a technology selection.

---

**Review state:** Phase 01-A reconciles the owner-approved implementation directions while preserving all five Accepted ADRs and seven ASRs. Retailer permission/fitness testing, detailed AI/security policies, unrelated data-lifecycle questions and measured NFR evidence remain pending.
