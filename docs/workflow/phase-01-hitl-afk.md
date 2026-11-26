# Phase 01 — HITL / AFK Execution Policy

Status: Initial operational policy
Scope: Batch 01, S-01 through S-04
Authority: PRD, architecture.md, ADR-001 through ADR-005 and AGENTS.md

## 1. Operating principle

AFK means autonomous execution within already approved requirements and interfaces.
HITL means human involvement is required before a consequential decision or acceptance.

AFK is not permission to invent requirements, change architecture or bypass review.

## 2. Slice classifications

Approved Phase 01-C execution order: `S-04 Foundation -> S-02 -> remaining S-04 -> S-01 -> S-03 -> Phase 01 integration`.

This sequencing refinement does not change the original 16 slices, four batches or Member A-D allocations. The limited S-04 Foundation is restricted to the custom user model and migration baseline. The shared PostgreSQL migration state is a HITL gate: built-in Django migrations are already applied, so no custom-user migration may be generated or executed until the owner approves a safe reset/rebuild or another reviewed recovery procedure.

### S-01 — Search & Style Clarification

Mode: Hybrid, AFK for approved core behavior; HITL for unresolved decisions.

AFK:
- Implement FR-01 and approved FR-03 behavior.
- Create tests for preserved search criteria, no-match results and preference conflicts.
- Integrate with the accepted S-02 retrieval interface.
- Implement AI-assisted summarization only after its provider, privacy boundary and input/output contract are approved.

HITL:
- FR-02 activation and client-evidence approval.
- AI summarization provider, privacy/data-sharing boundary and exact behavioral contract.
- Any change to search interpretation or preference priority.
- Any new retrieval responsibility outside the approved boundary.

### S-02 — Product Listings & Purchase Routes

Mode: Hybrid, HITL at external-source and data-permission gates.

AFK:
- Implement approved interfaces and data models.
- Build controlled fixtures and deterministic tests.
- Validate missing fields, stock labels and unusable links.
- Use approved Serper.dev discovery with `gl=pk`, optional user-selected city targeting and the approved Python processing boundary.
- Use static fixtures, pure parsers, URL-validation tests, mocked transports and API tests after implementation authorization.

HITL:
- Retailer access permissions and extraction feasibility.
- Retailer-specific access method and extraction-library approval where not already covered by approved supporting design.
- Approval of any new external source or retrieval technique.
- Claims of live source-data completeness.
- Live validation or extraction from the approved SAPPHIRE, Outfitters and Khaadi candidates.

### S-03 — Listing Freshness

Mode: Hybrid.

AFK:
- Implement timestamp-age evaluation using approved policies.
- Test the 24-hour boundary.
- Treat a missing `last_successful_source_check_at` as requiring a refresh attempt.
- Ensure failed attempts do not advance successful-check timestamps.
- Implement the missing/stale detail-view trigger and refresh orchestration using the shared S-02 metadata contract.

HITL:
- Refresh measurement profile and source-check evidence.
- Any change from view-triggered refresh to background refresh.

### S-04 — Authentication & Account Access

Mode: HITL for security-sensitive decisions; AFK for approved implementation details.

AFK:
- Implement the limited Foundation first: custom user, normalized unique email, custom manager, Django password hashing, email-verification state, `AUTH_USER_MODEL` and initial migration readiness.
- Keep JWT, Google, SMTP and Android authentication outside the Foundation unit.
- Implement approved access interfaces only in the later remaining-S-04 unit.
- Implement email/password registration/login, Google OAuth 2.0/OIDC sign-in and email recovery against approved contracts.
- Add tests for guest and authenticated access.
- Test backend owner-level authorization.
- Test approved safe-linking and account-isolation rules with controlled identities.

HITL:
- Shared-database reset/rebuild or another custom-user migration recovery procedure.
- OAuth client and exact SMTP configuration.
- Exact verified account-linking and shared-device isolation mechanisms.
- Offline authenticated-state policy.
- Changes to security boundaries or account-deletion guarantees.

## 3. Universal HITL triggers

Stop and request approval before:
- Changing an accepted ADR.
- Selecting a previously unapproved technology.
- Expanding data collection or external access.
- Inventing an unresolved OQ decision.
- Weakening authentication or authorization.
- Making deletion or retention guarantees.
- Changing canonical data ownership.
- Enabling provisional client features.
- Claiming an unmeasured NFR has passed.

## 4. AFK execution limits

Codex may:
- Inspect existing code.
- Propose implementation plans.
- Implement approved requirements.
- Add tests and fixtures.
- Run local checks.
- Correct defects within approved scope.
- Update implementation evidence.

Codex may not:
- Approve its own work.
- Mark a slice Accepted.
- Modify unrelated slices without approval.
- Change accepted architecture.
- Invent external service permissions.
- Commit secrets or expose environment variables.
- Claim tests passed without actual output.

## 5. Human approval protocol

Record one of:

- ACCEPT: implementation and evidence satisfy the approved criteria.
- REVISE: corrections are required; record exact reasons.
- REJECT: implementation or decision is not acceptable.

An approval applies only to the identified slice, version and reviewed changes.

## 6. Phase 01 entry and exit

Entry:
- Repository and source documents verified.
- Approved architecture and stack loaded.
- Relevant existing implementation inspected.
- Dependencies and blockers recorded.

Exit:
- Four slices individually reviewed.
- Required tests executed and recorded.
- Integration evidence exists.
- Human acceptance recorded.
- Master plan and evidence log updated.

## 7. Shared-PC execution control

- The four contributors use one physical PC, one IDE, one repository, one shared environment and one shared PostgreSQL development database.
- Only one implementation operator or Codex implementation task may be active at a time.
- No concurrent edits to shared files are permitted.
- Before a slice/task, record the operator, slice, current revision, branch, Git status and pre-existing changes.
- After a slice/task, record changed files, complete diff review, commands and actual results, human review state and intended next operator.
- A controlled handover must complete before the next operator starts. The next operator must re-check Git status rather than assume the previous state.
- Never reset, clean, overwrite or discard another contributor's uncommitted work.
