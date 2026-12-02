# ADR-001: Adopt a Modular Logical Architecture

- **Status:** Accepted — team-approved architectural style; module details remain provisional
- **Date:** 2026-11-08
- **Project:** Clothing Finder for Pakistan
- **Related drivers:** ASR-01–ASR-07; NFR-01–NFR-04; FR-01, FR-04, FR-09–FR-19

## Context

Clothing Finder combines search against external sources, offline favourites and results, synchronization, account operations, outfit composition, price conversion, comparison, size preferences and checklist behaviour. Their different concerns need understandable responsibilities and boundaries for human review and an AI coding agent. The team must choose a *logical* organization without prematurely choosing a runtime or deployment style.

## Options considered

1. **Primarily layered architecture:** familiar presentation/business/data layers and simple initial flow; grouping only by technical layer may obscure feature ownership and create cross-feature coupling unless further module rules are added.
2. **Modular logical architecture with explicit responsibilities (selected):** clear functional ownership and boundaries; requires design of interfaces and coordination of cross-module operations. Internal layering remains possible but is not mandated.
3. **Microservices:** independent deployment/scaling can be useful at large scale; operational, network and consistency costs are disproportionate to the known student-project scope and no deployment model has been approved.

## Decision

Adopt **Option B: a modular logical architecture**. Each significant capability has a documented responsibility; access across module boundaries occurs through explicitly defined interfaces. The candidate areas currently discussed are Listings/Search, Outfits/Checklist, Favourites/Sync, Account/Security, Currency/Budget, Size Preferences, and comparison/reporting responsibilities. **This list is provisional**: exact module boundaries, shared-data ownership and interactions are refined by ADR-002–ADR-005 and subsequent human review. This ADR **does not** choose frameworks, languages, databases, external providers, repository/blackboard/event-driven patterns or a deployment model.

## Rationale

Modularity helps isolate the architectural concerns raised by all seven ASRs and provides reviewable boundaries for the later AI-proposed project structure. It does not alone establish NFR compliance. A logical modular approach is compatible with appropriately simple implementation arrangements.

## Consequences

- **Positive:** easier responsibility tracing, scoped review, feature-focused testing and AI-agent guidance.
- **Negative:** interface planning and coordination effort; over-splitting could create unnecessary abstraction.
- **Risk:** vague boundaries could recreate tight coupling despite modular names.
- **Revisit when:** approved requirements or measured integration complexity justify combining/splitting logical responsibilities.

## Verification

Review the proposed initial project structure against a module-responsibility matrix; trace FR-01–FR-19 and ASR-01–ASR-07 to owners; flag direct cross-module internal-state access, unapproved components and inferred deployment/technology choices. The team must evaluate, not automatically accept, the AI proposal.

## AI-agent instruction derived from this ADR

> Preserve the team's modular logical architecture. Treat candidate modules as provisional until their boundaries are human-approved. Do not invent a framework, database, deployment style, or a new architectural pattern. Expose ambiguities for human review.

## Approval record

- **Abdullah (Role 02):** approved Option B with provisional module list and explicit follow-up on ownership/interfaces.
- **Broader team:** approved the modular *logical architectural style*, as reported by Abdullah on 8 November 2026.
- **Not included in this approval:** exact module boundaries, technology/provider selection, deployment, underlying repository/blackboard/event-driven style.
