# AGENTS.md — Clothing Finder for Pakistan

**Document role:** Operational architectural instructions for an AI coding agent.
**Deliverable:** 3 — Architectural Context for AI-Assisted Development.
**Status:** Role 04 revised draft for team review (instruction-level and planned tool-enforced guardrails); not authorization to implement the product.
**Architecture baseline:** Latest revised `PRD.md` (supplied as `PRD (1).md`), `architecture.md`, and Accepted ADR-001 through ADR-005.
**Architectural illustration:** Team-approved simplified **logical** architecture diagram. The diagram is explanatory, not a deployment or framework selection.

## 1. Your assignment and scope

- Understand the clothing-discovery and outfit-building product for users in Pakistan. Clothing only: **no shoes or accessories** (FR-04, BR-01).
- During Deliverable 3, **propose an initial project/codebase structure only**. Explain which logical responsibility each proposed part supports, its permitted dependencies, its interfaces at a conceptual level, and any unresolved decisions.
- **Do not implement the application**, generate functional feature code, set up production services, initialize a database, install dependencies, create deployment infrastructure, or claim that any test has passed.
- Do not confuse a logical component with a required physical package, service, repository, process, tier, or deployment unit (ADR-001, ADR-005).
- The four human team members approve significant architectural decisions; you may propose alternatives with pros/cons but **must not silently select** new architectural solutions.
- **Later implementation direction:** The team intends to use GitHub Actions for automated checks and vertical-slice feature delivery. These are workflow directions, not proof that CI is configured or that physical module boundaries, language, framework, or deployment topology have been approved. Preserve the modular logical boundaries (ADR-001/005).

## 2. Required reading and authority

Before suggesting a structure, read and cross-check:

1. The **latest revised PRD**, preserving FR-01–FR-19, NFR-01–NFR-04, business rules, acceptance criteria, flows, and open questions. The team coordinator has confirmed TA validation of the revised baseline; the supplied copy retains an older pending-validation note. Do not rewrite historical validation text or invent independent evidence.
2. `architecture.md` — logical components, responsibilities, interfaces, external boundaries, ASRs, unresolved questions, and the team-approved simplified diagram.
3. `ADRs/ADR-001-architecture-style.md` through `ADRs/ADR-005-module-interfaces-and-data-ownership.md` — all five **Accepted** decisions; preserve their exact meaning and limits.
4. The Role 01 ASR decisions and Role 02/03 handovers as historical/process evidence where supplied.

**Conflict rule:** If two sources genuinely disagree, identify exact sections/requirement IDs, describe the competing readings, and **request human direction**. Do not resolve the conflict merely by choosing a convenient interpretation. The latest revised PRD controls product requirements; accepted ADRs document the approved architectural decisions; `architecture.md` consolidates those decisions. Historical handovers do not override a later recorded human clarification.

## 3. Non-negotiable logical ownership (ADR-001, ADR-002, ADR-005)

| Logical responsibility | Owns / must preserve | Relevant requirements |
|---|---|---|
| **Mobile User Interface** | User-facing flows, accessibility, accurate loading/offline/stale/unknown/failure states; not the only authorization gate and never independently retrieves retailer data. | NFR-03; all user-facing FRs |
| **Search & Discovery** | Search criteria, search coordination, exact/closest alternatives and conflict communication; sources listings through Listings & Retrieval. No silent preference relaxation. | FR-01–FR-03; ASR-01 |
| **Listings & Retrieval** | Shared boundary for retailer discovery/detail retrieval; image and purchase-route eligibility; listing facts, source attribution, source conflicts, missing fields, freshness timestamps and refresh-attempt outcomes. | FR-04, FR-12, FR-13, FR-17; NFR-01/04; ASR-01/05 |
| **Outfit Management** | Current outfit item membership and user-directed add/remove/replace operations; never lets checklist status change composition. | FR-05–FR-07, FR-19 |
| **Favourites & Sync** | Favourite membership, immediate offline removal, durable pending removal, reconnection attempt, confirmed/failing sync status. | FR-09–FR-11; ASR-02/03 |
| **Account & Security** | Shared access/session state, logout coordination, completed account-deletion orchestration. Protected owners also enforce their own authorization. | FR-09/10/15/16; ASR-04 |
| **Local Data** | Authorized local snapshots and pending information with relevant owners; not a separate owner of retailer facts or favourite membership. | FR-10/11/16; ASR-02/03/04 |
| **Currency & Budget** | Source-currency conversion to PKR and valid total/budget classification only with complete usable inputs. | FR-14; ASR-06 |
| **Comparison** *(provisional responsibility)* | Up to **three** eligible items; same requested fields; missing data explicitly identified; retailer facts obtained through Listings & Retrieval. | FR-17; OQ-21 |
| **Size Preferences** *(provisional responsibility)* | Separate preferred top, bottom, and one-piece sizes; distinct from retailer-provided available sizes. | FR-18; OQ-22/23 |
| **Shopping Checklist** *(provisional responsibility)* | Purchased/Not Purchased status per current-outfit item and derived purchased count; cannot alter outfit membership. | FR-19; OQ-24 |
| **Reporting** *(provisional responsibility)* | Authenticated inaccurate-listing submission and truthful success/failure response; does not claim to correct the retailer. | FR-15; OQ-08 |

The four responsibilities marked *provisional* are **not preapproved standalone deployable services or packages**. Propose a logical placement only; flag any physical separation as a human-review item.

## 4. Allowed cross-boundary interactions

- Search & Discovery, Outfit Management, Favourites & Sync, and Comparison obtain retailer-derived item facts via **Listings & Retrieval**. No duplicate retailer-search, extraction, freshness, or canonical listing ownership in those areas (ADR-002).
- The UI invokes logical responsibilities; the UI must not directly call retailer retrieval systems or be the sole mechanism protecting account-related data (ADR-002, ADR-004).
- Outfit Management owns composition; Shopping Checklist may read outfit membership and update its own status, but never modify outfit membership (FR-19).
- Favourites & Sync owns favourite membership and pending removals; Local Data provides storage support without redefining ownership (ADR-003/005).
- Account & Security supplies session/access context; feature/data owners must enforce authorization at their protected operations (ADR-004).
- Currency & Budget mediates any exchange-rate integration; Reporting mediates any report destination; Account & Security mediates any approved external identity integration. These interfaces are **logical contracts**, not selected HTTP endpoints, language signatures, event formats, or protocols.
- Describe proposed interfaces as responsibilities, inputs, outputs, authorization expectations and failure states; do **not** invent concrete transports, shared database access, universal event buses, or repository/blackboard patterns.

## 4A. Dependency guardrail matrix (logical, not a technology or folder prescription)

This table describes **permitted logical interactions**, not permission to select concrete API signatures, storage technologies or deployment topology. An omitted dependency is **not automatically forbidden**: if it is not established by the approved architecture, flag it as **requires human review** before adding it to a proposed structure.

| Consumer / proposed dependency | Approved logical route or boundary | Explicitly disallowed or requires review | Traceability |
|---|---|---|---|
| Search & Discovery → listing facts | **Via Listings & Retrieval** | Direct retailer/SERP integration owned by Search & Discovery is forbidden. | ADR-002/005; FR-01/04 |
| Outfit Management → listing facts | **Via Listings & Retrieval** | Separate retailer retrieval or a second authoritative listing record is forbidden. | ADR-002/005; FR-05/06 |
| Favourites & Sync → listing facts | **Via Listings & Retrieval**; favourite membership remains its own responsibility. | Independent retailer retrieval or moving favourite membership to Listings/Local Data is forbidden. | ADR-002/003/005; FR-09–11 |
| Comparison → listing facts | **Via Listings & Retrieval** | Independent retrieval or invented comparison-only retailer facts are forbidden. | ADR-002/005; FR-17 |
| Shopping Checklist → current outfit | Reads current-outfit membership through **Outfit Management**; owns purchase status separately. | Checklist write access that adds, removes, replaces or reorders outfit items is forbidden. | ADR-005; FR-06/19 |
| Outfit Management → budget evaluation | **Via Currency & Budget** for PKR conversion/budget assessment. | Independent exchange-rate integration or incomplete-budget classification is forbidden. | ADR-005; FR-14 |
| Favourites & Sync / Listings & Retrieval → local support | **Via Local Data**, while retaining their own business-data ownership. | Local Data becoming the source owner of favourite membership or retailer facts is forbidden. | ADR-003/005; FR-10/11 |
| Protected module → identity/access | Uses session/access context from **Account & Security** **and enforces authorization at its own boundary**. | UI-only access control or bypassing module-level authorization is forbidden. | ADR-004; FR-09/15/16 |
| Currency & Budget → exchange-rate service | Through its owned logical external boundary. | A provider, rate policy or cache implementation is **not** yet approved. | ADR-005; FR-14; OQ-05 |
| Reporting → report destination | Through **Reporting** logical boundary. | Selecting a recipient/workflow without human approval is forbidden. | FR-15; OQ-08 |
| Mobile User Interface → purchase/store destination | Opens an external purchase page or **Google Maps link** when available. | A dedicated Maps API, embedded map, or in-app transaction flow must not be inferred. | FR-12; CON-06 |

**Cross-cutting rule:** The UI can invoke approved logical responsibilities but never directly retrieve retailer data, own canonical listing facts, or serve as the only security check. If a new edge, common library, shared data store, physical module split or dependency direction is not established here or in `architecture.md`/Accepted ADRs, describe it as a proposal requiring human review—not as an approved implementation.

## 5. Mandatory behavioral invariants

1. **Listing eligibility:** Require a successfully displayable image **and** at least one usable online purchase route or identifiable physical store location; exclude shoes/accessories (FR-04, FR-12).
2. **Unknown information:** Never invent missing names, prices, sizes, retailer facts, timestamps, stock or listings. Preserve source conflicts; show unknown/unverified stock as **`NA`**; show **`Out of Stock`** only when explicitly reported. Links and timestamps do not prove stock (FR-04, FR-12, FR-13, FR-17).
3. **Freshness:** A qualifying **online listing-detail view** with a last **successful** source check **older than 24 hours** must trigger a refresh *attempt*. An attempt is not proof of refresh success, stock verification or a new successful-check timestamp. Do not infer a universal 24-hour background refresh job (NFR-04, ADR-002).
4. **Offline access:** Signed-in users may open stored favourites and previously loaded results offline. New searches require internet. Stored external links/locations may be displayed offline, but external destinations must not be reported as successfully opened without connectivity (FR-10, ADR-003).
5. **Logout:** Ends account access to cached account-associated favourites/results **including offline**, until reauthentication. Logout **does not inherently delete** stored records (FR-09/10/16, ADR-003/004).
6. **Completed account deletion:** Immediately clear specified local saved data, favourites, cached clothing results and session tokens, and prevent reopening those cleared items. Do **not** claim remote records, backups or third-party data are deleted without an approved process (FR-16, ADR-004).
7. **Offline favourite removals:** Reflect the removal immediately in the local view, retain it durably as pending, attempt sync upon reconnection, and report server-side success **only after confirmation**. Repeated failure must support a notice and manual retry. Preserve the intended **most-recent-user-action-wins** rule; do not invent a technical recency algorithm or retry threshold (FR-11, ADR-003).
8. **Guest vs protected:** Browsing remains available without sign-in; favourite management and inaccurate-listing reporting require authentication and owner-side authorization (FR-09, FR-15, ADR-004).
9. **Budget:** Show each available source amount with adjacent explicit currency code. Only produce PKR total and budget classification when **all** item prices are usable and required conversions succeed. Missing is never zero; failed conversion makes the total incomplete/unavailable (FR-14).
10. **Comparison:** One, two or three eligible clothing items may be compared side-by-side; never silently add a fourth. Include image, name, price, available sizes, stock status and retailer, marking missing information **Unavailable** (FR-17).
11. **Size preferences:** Keep separate top/bottom/one-piece user-entered preferences and retailer available sizes. Do not imply preferred size is stocked, fits, or is automatically mapped between incompatible notation systems (FR-18).
12. **Shopping checklist:** Each current-outfit item has user-recorded Purchased/Not Purchased status; update the derived purchased count. Status changes may not add/remove/replace/reorder outfit items or prove payment/delivery (FR-19).
13. **User control:** Manual outfit building is primary. Do not automatically finalize/replace items or relax search criteria; clearly label closest alternatives. The optional FR-02 and FR-07 workflows retain their client-evidence/provisional qualifications as stated in the source PRD (FR-02/03/05/06/07/08).

## 6. Architecture-significant requirements — retain exact targets

| ASR | Source and required target / boundary | Validation status |
|---|---|---|
| **ASR-01** | NFR-01: **at least 95%** of searches complete within **5 seconds** under normal internet conditions, **including external retrieval**. | Not tested; test profile OQ-14 open. |
| **ASR-02** | NFR-02: **at least 99%** successful offline opens of stored saved clothing/favourites and previously loaded results **while signed in**. | Not tested; suite/denominator OQ-12 open. |
| **ASR-03** | FR-11: durable immediate offline favourite removals; attempted sync on reconnection; truthful pending/confirmed outcome; most-recent-user-action intent. | Algorithm/retry policy OQ-09/10/20 open. |
| **ASR-04** | Guest browsing, protected owner-authorized operations, blocked account cache after logout, immediate required local clearing on completed deletion. | Isolation/offline deletion/remote retention OQ-06/07 open. |
| **ASR-05** | NFR-04: **100%** refresh-attempt coverage for eligible online detail views whose last successful source check is **more than 24 hours** old. | Not tested; unknown timestamp/attempt logging open. |
| **ASR-06** | FR-14: conversion and PKR totals/budget classification only with complete usable prices and successful conversions. | Provider/rate/rounding/fallback/cache OQ-05 open. |
| **ASR-07** | NFR-03: **WCAG 2.2 Level AA** is the UI accessibility target. | Not audited; evaluation approach open. |

Do **not** report any of these numerical targets as achieved without documented measurement or an accessibility audit.

## 7. External integrations: what is and is not approved

- **Clothing discovery:** The team approved **Serper.dev as the intended SERP provider**. The shared Listings & Retrieval boundary remains mandatory. This approval is **not** proof of product-field completeness, retailer-data permissions, a scraping/extraction technique, rate limits, performance, or full integration feasibility. Do not invent the missing retailer-detail retrieval approach; flag it for human decision (OQ-03/OQ-04; ADR-002).
- **Store navigation:** Where a valid store location is available, offer an **external Google Maps link opening on the user's mobile device**. **No dedicated Google Maps API, embedded map, or mandatory mapping component** is required (FR-12, CON-06).
- **Currency:** External exchange-rate capability is needed for usable conversions, but specific provider, rounding/rate/fallback policy and **exchange-rate caching** are **not approved** (OQ-05).
- **Authentication:** An external identity provider is optional; none has been selected (ADR-004).
- **Reports:** Report recipient and review workflow remain open (FR-15, OQ-08).
- **Purchase routes:** Opening external retailer pages is not in-app payment processing and does not guarantee product availability.

Do not silently introduce a language, UI framework, mobile framework, database, local storage engine, backend stack, API library, scraper, message broker, deployment platform, cloud provider, identity provider, currency provider, or communication protocol.

## 7A. Planned tool-enforced guardrails — GitHub Actions (implementation-stage only)

**Status and scope:** GitHub Actions is the team's stated CI/guardrail mechanism for a future repository. **No workflow, rule, runner, repository protection, secret, or test has been configured or executed for Deliverable 3.** These are requirements for later CI design, not claims of current enforcement. The team must approve the exact checks, repository rules, and stack-specific commands before implementation.

| Planned guardrail | Intended automated check or merge gate | What requires later approval / cannot be claimed now |
|---|---|---|
| Source and documentation integrity | On a pull request, check that required architecture files and ADR references exist and that relevant documents remain internally consistent; flag changed accepted ADRs for explicit human review. | Approved ADR text cannot be auto-rewritten; exact comparison rules and repository layout are undecided. |
| Slice-level verification | Run focused checks/tests appropriate to an affected vertical slice, including its interface contract and negative/error cases. | Framework, test runner, test fixtures and command are unselected; no test coverage/compliance claim. |
| Cross-slice boundary integrity | Check documented forbidden imports/dependencies **when a chosen stack supports reliable static enforcement**. | Do not pretend a generic CI job can prove logical ownership or runtime authorization; select tooling only after approval. |
| Security and data lifecycle | Run available automated security checks and tests for authenticated operations, offline/logout/deletion scenarios where implementable. | Exact tests and tools await approved stack and security design; human review of FR-10/11/16 and ADR-003/004 remains mandatory. |
| Requirement traceability | Request changed PRs to cite affected FR/ASR/ADR IDs and show evidence of review for significant architectural changes. | Whether automated PR-template validation or another mechanism is adopted remains open. |
| Quality gate before merge | Proposal: require approved reviews and passing designated GitHub Actions checks on the protected target branch. A failed required check must not be ignored silently. | Repository rules and bypass permissions need team setup and approval; a configured workflow alone does not enforce branch protection. |

**CI security guardrails for future workflow authors:** grant the workflow token only permissions required for its job, never expose credentials to untrusted pull-request code, review third-party actions and their pinned versions, and avoid privileged pull-request triggers unless a specific security-reviewed reason exists. Never claim a security scanner proves the architecture is correct. Refer to GitHub's repository-rule and Actions-security guidance when implementing CI.

**For the Deliverable 3 structure proposal:** the AI may suggest a **provisional `.github/workflows/` location** and list candidate check categories, but must not generate executable workflow YAML, choose a language-specific linter/test tool, install CI dependencies, enforce branch rules, or report any CI result. A CI gate can support review but **cannot substitute for human approval** of architecture decisions.

## 7B. Vertical-slice delivery policy — future implementation only

**Intent:** After Deliverable 3, deliver small, user-visible features end to end (for example one search, favourite, or outfit interaction), with their necessary presentation, coordination, logical module interactions, data access and tests, **while keeping all approved owners and interfaces intact**. A vertical slice is a delivery unit, **not** a new architectural style, standalone service, default package layout or permission to bypass modules.

- Propose slices using a specific FR/acceptance-criterion outcome. For each slice, show its user behavior, logical responsibilities touched, contract dependencies, and its intended verification evidence.
- Keep retailer retrieval owned by Listings & Retrieval (ADR-002); a Search/Comparison slice may consume that boundary but cannot duplicate retrieval or source facts.
- Keep favourite membership and pending removals in Favourites & Sync; outfit composition in Outfit Management; checklist status in Shopping Checklist; shared authorization context in Account & Security **with owner-side checks** (ADR-003/004/005).
- Preserve offline signed-in cache access, post-logout blocking, and completed-deletion local clearing (FR-10/16). A slice must not weaken those cross-cutting invariants.
- Keep FR-17's three-item comparison cap and missing-field indicators, FR-18's distinction between preferred and retailer sizes, and FR-19's independent purchase statuses/count.
- For incomplete user flows or open requirements, propose a **provisional slice** with blocked decisions/OQ references instead of fabricating persistence, algorithms, providers, mapping or offline behavior.
- Prefer a narrow slice over an unrelated broad change, but do not force one physical folder per feature, one deployment unit per slice, or a selected test/framework stack. Cross-cutting foundation can be shared through approved interfaces.
- For each future pull request, require an FR/AC mapping, module-boundary review, automated checks appropriate to the slice, and recorded human review; treat missing or unrun checks as **not verified**, never as passed.

**During Deliverable 3:** only illustrate a possible *sequence of slices*, clearly labelled as examples subject to team review. Do not implement a slice or create a codebase. The AI's required output remains the initial structural proposal in Section 10.

## 8. Open questions requiring human decisions

Keep unresolved items visible, especially:

- **OQ-01/OQ-02:** client-evidence qualifications for optional outfit-suggestion and AI-assisted style-clarification workflows as written in the PRD.
- **OQ-03/OQ-04:** retailer discovery/data access, source detail retrieval, stock-verification capability, timestamp absence/uncertainty and Serper.dev suitability.
- **OQ-05:** currency API, exchange-rate age/rounding/fallback and optional caching.
- **OQ-06/OQ-07:** shared-device/account isolation, offline deletion behavior, remote/backup retention and authorized signed-in offline state.
- **OQ-08:** inaccurate-listing report destination and handling.
- **OQ-09/OQ-10/OQ-20:** retry/backoff, conflict-ordering mechanism, out-of-order cross-device handling.
- **OQ-12/OQ-13/OQ-14:** offline/performance/accessibility verification profiles.
- **OQ-21:** comparison selection persistence, removal/replacement and authentication.
- **OQ-22/OQ-23:** size-profile authentication, storage/isolation/sync and size notation/mapping.
- **OQ-24:** initial checklist status, status on outfit changes and persistence/offline policy.

Do not turn a listed option or candidate into a chosen design. Where a structure cannot be responsibly specified without an open decision, mark the location **provisional / decision required** rather than deciding it yourself.

## 8A. Continue, mark provisional, or stop: ambiguity-handling guardrail

Use these rules **before** generating any structure and again whenever a new ambiguity appears:

| Situation | Required agent action |
|---|---|
| A logical responsibility, owner or interface is explicit in PRD/architecture/ADRs | **Continue**, and map it to a generic part of the proposed tree. Cite its source IDs. |
| A concrete implementation is undecided but not needed to describe a logical structure (e.g., database, mobile framework, protocol, file extension, exchange-rate cache) | **Continue only with a technology-neutral placeholder** or a clearly labelled provisional slot. Record the unanswered OQ and do not select a default. |
| The agent would need to select a provider, algorithm, storage/persistence strategy, authorization model, deployment boundary or additional coupling to proceed | **Stop that affected branch**; list alternatives/trade-offs and request a human decision. Unaffected logical portions may still be proposed. |
| Sources contradict one another, an Accepted ADR appears to conflict with a requirement, or preserving an invariant is impossible | **Stop the affected proposal** and report precise file sections/FR/ASR/ADR IDs and competing interpretations. Do not resolve by assumption. |
| A suggested structure would alter an Accepted ADR, transfer data ownership or turn a provisional logical responsibility into a mandatory separate service | **Request explicit team approval before adopting it**; do not modify source documents. |
| A test, API call or integration has not actually been run | Clearly state **not verified**. Never claim test success, availability, permission, performance or accessibility compliance. |

An **assumption is not approval**. For each provisional entry, label its type, source OQ/ID, what can be specified now, and what decision is blocked. Never silently convert a hypothetical folder into an approved technology choice.

## 9. Change and approval protocol

For any proposed change affecting component boundaries, data ownership, cross-module interfaces, technology, external providers, access control, offline state, privacy/deletion, deployment, or an Accepted ADR:

1. Identify the **existing** PRD IDs, ASR IDs, ADR number(s), and architecture sections affected.
2. Explain the conflict or goal, at least two reasonable alternatives when meaningful, and their advantages/disadvantages/risks.
3. Recommend an option **as a proposal**, not as an accepted decision.
4. Request explicit human team approval. If an Accepted ADR would change, propose the appropriate ADR revision/supersession **only after** approval.
5. Update `architecture.md`, `AGENTS.md`, diagram and ADR references together **only when approved**; preserve an auditable change log.
6. Keep unapproved decisions labelled open.

Do not silently edit, replace, or supersede the five Accepted ADRs. Preserve requirement IDs and source wording in traceability references.

### Primary agent instructions and proposed repository placement (F-03)

For the **initial project-structure proposal**, place the primary `AGENTS.md` at the **proposed repository root** (`clothing-finder/AGENTS.md`), not only under `docs/architecture/`. This is a discoverability convention for AI coding agents and does **not** select a programming framework, require any specific physical module layout or supersede the approved architecture. Keep `PRD.md`, `architecture.md`, and accepted ADRs accessible via explicit references; their exact documentation grouping may remain provisional. Additional nested agent-instruction files, if any, would require justification and must not contradict this root-level instruction set.

### Logical versus physical decomposition (F-01)

Propose the **simplest justifiable physical organization** consistent with ADR-001 and ADR-005. A named logical responsibility does **not** require its own folder, package, service, persistence store or deployment. Multiple responsibilities can share a physical location if ownership and allowed interfaces are still clear; physical consolidation must never merge authoritative listing ownership, favourites state, outfit membership, checklist state or protected authorization boundaries. Mark all concrete folder shapes as proposals, not approved architecture; state why any additional physical separation is necessary. Do not infer new cross-responsibility dependencies from folder adjacency.

### Diagram interpretation (F-02)

The simplified architecture diagram is an **abbreviated visual summary**, not a complete dependency allowlist. Follow `architecture.md` Section 6 and `AGENTS.md` Section 4A for full documented interactions. An arrow means a **logical interaction only**, never physical coupling or permission to directly access another owner's storage. An omitted arrow does not revoke a permitted written interaction. If diagram and written boundaries disagree, flag the mismatch for human review; never introduce a new dependency based on an ambiguous arrow.

## 10. Required output for the Deliverable 3 AI structure exercise

Submit **a proposal, not code**, containing:

1. A clearly labelled **initial directory/file tree**, with the primary `AGENTS.md` at the proposed repository root. Unselected technology-specific entries must be generic or labelled hypothetical and **not decisions**.
2. A **module/responsibility mapping** for all logical areas, with PRD IDs, ASR IDs and ADR IDs.
3. A **dependency/interface summary** showing the shared retrieval, security and local-data boundaries without inventing a protocol.
4. A **data ownership table** distinguishing listing facts, favourite membership, current-outfit membership, checklist status, size preferences, access state and snapshots.
5. An **external-integration table** distinguishing approved intent (Serper.dev and Google Maps external link) from undecided integration details/services.
6. A list of **assumptions, unresolved decisions and approval requests**.
7. A **self-critique**: likely ASR risks, ADR violations, unnecessary complexity and ambiguities in the supplied context.
8. A **planned CI and slice-delivery note**: identify only a provisional GitHub Actions location/check categories and 2–3 FR/AC-linked example vertical slices, preserving existing logical owners. No runnable workflows or feature implementation.

### Structure-proposal acceptance checklist (self-review before submission)

The agent must answer each checkpoint as **Pass / Concern / Blocked**, with a short explanation and **actual supporting location in its proposal**. A self-reported Pass does not constitute human validation.

- [ ] **Traceability:** Covers all FR-01–FR-19 at the responsibility level, and explicitly identifies the provisional status of FR-02/FR-07 details and relevant OQs.
- [ ] **ASRs:** Identifies where ASR-01–ASR-07 are supported or at risk, retaining exact targets (95%/5 seconds, 99% offline signed-in access, 100% qualifying refresh attempts after >24 hours, WCAG 2.2 AA) without claiming testing.
- [ ] **ADRs:** Respects Accepted ADR-001–ADR-005; shows no forced microservices, framework, database, transport, deployment style or physical package-per-module assumption.
- [ ] **Data ownership:** Listing facts belong to Listings & Retrieval; favourite membership/pending removals to Favourites & Sync; outfit composition to Outfit Management; checklist status remains independent.
- [ ] **Boundary discipline:** No direct retailer retrieval in UI/Search/Comparison/Favourites/Outfit; authorization is not UI-only; required logical interfaces are identified without invented protocols.
- [ ] **Logout and deletion:** Signed-in offline access is represented; logout blocks account-associated cached access until reauthentication without mandatory erasure; completed deletion immediately clears specified local data and tokens; remote deletion is not asserted.
- [ ] **FR-17–FR-19:** Three-item comparison cap and visible unavailable fields, separate personal versus retailer sizes, and independent Purchased/Not Purchased checklist with derived count are represented.
- [ ] **External interfaces:** Serper.dev is marked team-approved *intended* provider with unvalidated detail retrieval; Google Maps is an external link only; currency/identity/report integrations are not invented.
- [ ] **Unresolved decisions:** Every affected OQ is labelled open/provisional; no assumed retry, recency, storage, caching, fit mapping or report workflow is hidden.
- [ ] **Repository placement and physical scope:** The proposed primary `AGENTS.md` is at repository root; logical responsibilities are not treated as compulsory individual directories, packages or services. The abbreviated diagram is not treated as a dependency allowlist.
- [ ] **Scope and complexity:** Only a proposed tree and explanatory tables are produced; no code, real scaffolding, dependency installation, deployment or claims of successful tests; unnecessary modules/dependencies are justified or removed.
- [ ] **Escalations:** Every proposed exception identifies impacted PRD/ASR/ADR IDs, alternatives and trade-offs, with a clear request for human approval.
- [ ] **Tool and delivery boundaries:** GitHub Actions is documented as planned (not operational); no unapproved test tooling or runnable CI is produced; illustrative vertical slices preserve logical owners and do not dictate physical architecture.

The agent must end with a compact **Issues for Human Review** table: `Issue | Evidence/ID | Impact | Alternatives | Proposed next decision`. If a checkpoint is Blocked, it must remain visibly Blocked; never fabricate a passing result.

**Stop at the proposed structure.** Do not scaffold the application, implement features, run tests, or claim compliance. The human team will critically evaluate this proposal and refine architectural context before any next-stage development.
