# ADR-005: Define Explicit Module Contracts and Logical Data Ownership

- **Status:** Accepted — approved by Abdullah and broader team (team approval reported by Abdullah on 8 November 2026)
- **Date:** 2026-11-08
- **Project:** Clothing Finder for Pakistan
- **Related drivers:** ASR-01–ASR-07; FR-04, FR-06, FR-09–FR-19; NFR-03; CON-04; OQ-05, OQ-21–OQ-24

## Context

ADR-001 approves a modular *logical* architecture, but modules may need the same listing facts and account context. Direct data access could cause conflicting values, duplicate retrieval and unclear accountability. Newly added TA features (FR-17 comparison, FR-18 preferred sizes, FR-19 checklist) also require ownership without assuming their persistence. External currency data, listing reports, and accessibility are cross-cutting concerns.

## Options considered

1. **Direct internal access/shared mutable data:** quick initial coding; strong coupling, uncontrolled updates and inconsistent source handling.
2. **Explicit responsibility-owned interfaces with logical data ownership (recommended):** predictable read/command contracts and replaceable external integration boundaries; up-front contract and coordination work.
3. **Universal event-driven or blackboard/repository-centric communication:** may help specialized workloads but adds ordering/coordination or unrestricted shared-state concerns; no such universal architectural pattern is justified or approved here.

## Decision

**Selected Option B.** Assign **logical** ownership and require other responsibilities to use documented operations rather than directly edit another owner's internal state. The following are **proposed owners**, not final physical module names or storage choices:

| Data / operation | Proposed logical owner | Rule / consumers |
|---|---|---|
| Retailer-derived listing facts, provenance, last successful source check | Listings / Retrieval | Search, comparison, favourites and outfits receive listing views through its contract (ADR-002) |
| Favourite membership, pending offline removals | Favourites / Sync | Only this responsibility changes favourite state (ADR-003) |
| Persisted local listing snapshots | Local Data, coordinated with Listings and Security | Stores available data for authorized offline reads; does not overwrite retailer facts |
| Session state, logout, deletion coordination | Account / Security | Owning modules still authorize protected operations (ADR-004) |
| Current outfit item membership | Outfits | Checklist-status changes never change composition (FR-19) |
| Checklist statuses and purchased count | Outfit / Checklist responsibility, provisional | Count derives from current user-recorded statuses; lifecycle/persistence OQ-24 open |
| Comparison selection (maximum three) | Comparison responsibility, provisional | Consumes Listings; missing data marked, persistence/auth OQ-21 open |
| Top/bottom/one-piece preferred sizes | Size Preference responsibility, provisional | Separate from retailer available sizes; auth/persistence/mapping OQ-22/23 open |
| Currency conversion and budget evaluation | Currency / Budget responsibility | Return PKR total only when every source price usable and conversions succeed (FR-14) |
| Inaccurate listing reports | Reporting responsibility, provisional | Auth required; recipient/workflow OQ-08 open |

External retailer-source retrieval belongs behind the Listings boundary (ADR-002); exchange-rate access behind Currency/Budget; potential identity integration behind Account/Security; report forwarding behind Reporting. The specific protocols and providers are undecided. All UI-facing responsibilities must target WCAG 2.2 AA (NFR-03), with actual conformance verified later. Exchange-rate caching suggested by Minahil is **not approved** and rate policy remains OQ-05.

The team has **not** selected a repository architecture, blackboard architecture, heterogeneous architecture, universal event bus, API technology, database, or deployment model. Module names/boundaries can be refined in `architecture.md` only through documented human-reviewed changes consistent with these logical ownership principles.

## Rationale

This resolves the key issues deferred from ADR-001—shared data ownership and cross-module communication—at a **logical** level, without inventing persistence models or services. It limits architectural drift when the AI agent proposes a project structure.

## Consequences

- **Positive:** accountable owners, consistent listing semantics, simpler verification of cross-feature invariants and external-provider substitution in principle.
- **Negative:** contracts need maintenance; workflows such as deletion/sync span several responsibilities.
- **Risk:** too many tiny interfaces or wrong ownership split can increase coupling rather than reduce it.
- **Revisit when:** approved requirements or evidence of excessive coordination warrant changing boundaries.

## Verification

Review AI-proposed component dependencies and data writes against the table. Assert comparison uses Listings (FR-17), shows at most three items and marks missing information; size preferences remain distinct from retailer sizes (FR-18); checklist status changes do not alter outfit membership (FR-19); incomplete currency conversions produce no PKR budget classification (FR-14). Audit each user-facing flow against applicable WCAG 2.2 AA criteria, rather than asserting automatic compliance.

## AI-agent instruction derived from this ADR

> Access shared facts and operations only through their approved logical owner's interface. Never mutate another responsibility's internal state or call external retailers directly from unrelated features. Keep size preferences, retailer sizes, outfit membership and checklist status semantically distinct. Do not introduce extra patterns, integration providers, persistence policies or protocols without human approval.

## Approval record

- **Abdullah:** approved Option B's logical ownership and interfaces, subject to later refinement of exact module boundaries; confirmed this is not an approval of repository, blackboard or heterogeneous architecture.
- **Broader team:** approved, as reported by Abdullah on 8 November 2026. **Accepted** applies to the described logical decision and stated conditions only; unresolved implementation details remain unapproved.
