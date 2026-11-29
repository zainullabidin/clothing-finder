# Clothing Finder — Master Implementation Plan

Version: 2.0
Baseline: D4 corrected 15-slice implementation baseline (FR-02 and FR-07 removed; S-11 removed)
Status: S-01 through S-10 and S-12 through S-16 implemented and under human review. FR-02 (AI style clarification) and FR-07 (complete outfit suggestions) removed — insufficient identifiable client evidence. S-11 (Complete Outfit Suggestions) removed accordingly. Live retailer extraction remains gated pending per-retailer approval.

## 0. Product objective

Build an Android clothing-discovery and outfit-planning application for Pakistan that helps users find eligible clothing, understand uncertainty, create and revisit outfit choices, and access truthful purchase routes while preserving user control, accepted logical ownership and the documented security/offline boundaries.

## 1. Project rules

- Preserve PRD requirements and ADR-001 through ADR-005.
- Android application: Kotlin and Jetpack Compose.
- Backend: Django REST Framework.
- Server database: PostgreSQL, using the existing Django configuration and the shared development instance on the team's single PC.
- Android local database: Room.
- Background execution: WorkManager.
- Demonstration hosting: locally hosted backend.
- SERP discovery: Serper.dev.
- Serper.dev discovery uses Pakistan geographic targeting (`gl=pk`) and supports optional city-level targeting.
- Python processes discovered retailer URLs and extracts only available product facts and image references; per-retailer permission and feasibility remain validation gates.
- Version control: GitHub.
- No new architecture or technology decisions without approval.
- All slices require individual implementation, testing, review and integration evidence.

## 2. Batch allocation

| Batch | Member A | Member B | Member C | Member D |
|---|---|---|---|---|
| 01 | S-02 | S-01 | S-04 | S-03 |
| 02 | S-05 | S-08 | S-06 | S-07 |
| 03 | S-09 | S-10 | S-12 | ~~S-11~~ |
| 04 | S-13 | S-14 | S-15 | S-16 |

Each member receives four slices, one per batch.
Member names remain A-D until the team records the actual mapping. The allocation is complete at the role level but the name-to-role mapping remains an administrative open item.

The four contributors share one physical PC, one IDE, one repository and one development environment. Work is sequential, with one active implementation operator and one Codex implementation task at a time; concurrent edits to shared files are prohibited.

## 3. Slice register

Unless a slice section states an additional approved condition, its acceptance baseline is the complete set of acceptance criteria attached to its listed PRD requirements, together with applicable business rules, edge cases and NFRs. Step 3 of the slice workflow must enumerate the exact AC IDs and tests before implementation begins.

### Batch 01 — Search, Listings and Account Foundation

| ID | Slice | Requirements | Owner | Initial status |
|---|---|---|---|---|
| S-01 | Search & Style Selection | FR-01, FR-03 | B | Under Review |
| S-02 | Product Listings & Purchase Routes | FR-04, FR-12, FR-13 | A | Under Review |
| S-03 | Listing Freshness | FR-13, NFR-04 | D | Under Review |
| S-04 | Authentication & Account Access | FR-09, FR-10, FR-15, FR-16 foundation | C | Under Review |

S-01:
- Preserve entered search criteria.
- Explain preference conflicts and closest alternatives.
- FR-02 (AI-assisted style clarification) **removed** — insufficient identifiable client evidence (project owner authorized, 29 Nov 2026).

S-02:
- Centralized Listings & Retrieval.
- Serper.dev is the approved SERP discovery provider, using `gl=pk` and optional user-selected city targeting.
- Python processes discovered URLs for any relevant Pakistani clothing retailer and extracts available product information and image references.
- Validate retailer retrieval feasibility, permissions and data completeness.
- Use Serper's free allowance only; no paid credits or automatic upgrades without explicit owner approval.
- Keep Serper credentials server-side and report usage/remaining allowance where available.
- SAPPHIRE, Outfitters and Khaadi are the approved validation sample; separate human approval remains required before live extraction.
- Display eligible listings, details, available stock information and purchase routes.
- Google Maps uses an external link, not a dedicated Maps API.
- The implemented acceptance candidate uses deterministic local fixtures only. No live Serper call, retailer request or paid operation occurred; candidate retailer extraction remains disabled pending separate approval.

S-03:
- Evaluate the last successful source-check timestamp.
- Trigger refresh attempts on eligible online detail views older than 24 hours.
- Failed attempts do not advance the successful-check timestamp.
- A missing `last_successful_source_check_at` triggers a refresh attempt.

S-04:
- Public guest browsing.
- Custom Django user model established before the first project migration.
- JWT API authentication.
- Email/password registration and login.
- Required email verification.
- Google Sign-in through OAuth 2.0 / OpenID Connect.
- Email password recovery.
- Initial email delivery uses an existing SMTP account with credentials in environment variables; automated tests use console/in-memory email only.
- Do not adopt a paid transactional email provider initially.
- Manual Google linking for existing users only through Account Settings after authenticating to the existing account.
- Matching email addresses never automatically link existing accounts.
- Verified Google sign-in may create a new account when no identity/account collision exists.
- Account isolation across users and sign-in methods.
- Authentication for protected operations.
- Authorization enforced by the responsible backend owner, not merely by the UI.

Integration order:
1. Limited S-04 Foundation establishes the custom user model and migration baseline only.
2. S-02 establishes centralized listing retrieval and shared source-check data contracts.
3. Remaining S-04 implements the approved authentication capabilities.
4. S-01 consumes accepted S-02 retrieval.
5. S-03 consumes S-02 source-check metadata and owns freshness triggering/orchestration.
6. Phase 01 integration follows slice evidence and human review.

### Batch 02 — Favourites, Offline Access and Security

| ID | Slice | Requirements | Owner | Initial status |
|---|---|---|---|---|
| S-05 | Favourite Management | FR-09 | A | Under Review |
| S-06 | Offline Access & Logout Protection | FR-10, NFR-02 | C | Under Review |
| S-07 | Account Deletion | FR-16 | D | Under Review |
| S-08 | Favourite Synchronization | FR-11 | B | Under Review |

S-05:
- Save, view and remove authenticated-user favourites.
- Favourites & Sync owns membership.

S-06:
- Signed-in offline access to stored favourites and previously loaded results.
- Logout blocks account-associated cached access.
- Reauthentication restores authorized access.

S-07:
- Clear required local saved data and cached results after completed deletion.
- Coordinate with S-08 to prevent pending synchronization from recreating deleted-account records.
- Do not claim backup or third-party deletion without evidence.

S-08:
- Durable pending removal state.
- Automatic retries after reconnection.
- Persistent failure notification and manual retry.
- Server confirmation before reporting synchronization success.
- Most-recent-user-action-wins.
- Unresolved clock-order cases require human review.

Recommended integration order:
S-05 → S-06 → S-08 → S-07.

S-07 and S-08 require coordinated contracts and testing.

### Batch 03 — Outfit Creation and Personalization

| ID | Slice | Requirements | Owner | Initial status |
|---|---|---|---|---|
| S-09 | Current Outfit Creation & Customization | FR-05, FR-06 | A | Under Review |
| S-10 | Currency & Outfit Budget | FR-14 | B | Under Review |
| S-11 | ~~Complete Outfit Suggestions~~ | ~~FR-07, FR-03.6~~ | D | **Removed** |
| S-12 | Colour & Skin-Tone Guidance | FR-08 | C | Under Review |

S-09:
- Manual outfit creation is the primary path.
- User controls addition, removal and replacement.

S-10:
- Use Frankfurter v2.
- Represent dated exchange rates truthfully.
- No assumed fallback rate or date.
- Incomplete conversions prevent budget classification.

S-11:
- **Status: Removed — FR-07 (complete outfit suggestions) and FR-02 (AI style clarification) removed by project owner authorization (29 Nov 2026). Insufficient identifiable client evidence for both features. S-11 had no independent requirements beyond FR-07 and FR-03.6 (which is inactive without FR-07). No implementation was produced.**
- S-09 manual outfit creation remains primary and unchanged.

S-12:
- Optional advisory guidance.
- No mandatory guidance inputs.
- Never silently modify or filter search criteria.

Execution:
S-09 and S-12 can start independently.
S-10 follows outfit and currency readiness.
~~S-11~~ removed (FR-07 removed).

### Batch 04 — Additional Requirements and Reporting

| ID | Slice | Requirements | Owner | Initial status |
|---|---|---|---|---|
| S-13 | Clothing Comparison | FR-17 | A | Under Review |
| S-14 | Personal Size Profile | FR-18 | B | Under Review |
| S-15 | Shopping Checklist | FR-19 | C | Under Review |
| S-16 | Inaccurate Listing Reports | FR-15 | D | Under Review |

S-13:
- Guest-accessible temporary comparison.
- Maximum three items.
- Removal and replacement permitted.
- Missing ordinary information marked Unavailable.

S-14:
- Login required.
- Synchronized preferences across devices.
- Tops, bottoms and one-piece clothing remain separate.
- No automatic size conversion or fit inference.
- Coordinate account deletion with S-07.

S-15:
- Device-local offline checklist.
- Initial status: Not Purchased.
- Status survives application restart.
- Removing or replacing outfit items updates checklist membership.
- No cross-device synchronization.
- Status changes never modify outfit composition.
- Logout and deletion lifecycle decisions remain open.

S-16:
- Authenticated report submission.
- Django Admin review.
- Truthful success and failure feedback.
- No invented external reporting service.

## 4. Dependencies

Batch 01:
- S-02 precedes integrated acceptance of S-01 and S-03.
- The limited S-04 Foundation precedes S-02 because the custom user model must be fixed before project migrations accumulate. Remaining S-04 follows S-02.
- S-02 owns freshness fields and source-check contracts; S-03 owns missing/stale timestamp triggers and refresh orchestration.

Batch 02:
- S-05 and S-06 establish the favourite/offline foundation.
- S-08 depends on S-04, S-05 and S-06.
- S-07 depends on S-04, S-05 and S-06 and coordinates with S-08.

Batch 03:
- S-09 depends on S-02.
- S-10 depends on S-02 and S-09.
- ~~S-11~~ removed.
- S-12 depends on S-01.

Batch 04:
- S-13 depends on S-02.
- S-14 depends on S-02; authentication is required by the approved policy.
- S-15 depends on S-09.
- S-16 depends on S-02 and S-04.

These are logical prerequisites, not requirements for separate physical packages or services.

## 5. Requirement coverage

| Requirement | Slice ownership |
|---|---|
| FR-01 | S-01 |
| FR-02 | Removed (insufficient client evidence) |
| FR-03 | S-01 (FR-03.6 inactive with FR-07 removal) |
| FR-04 | S-02 |
| FR-05 | S-09 |
| FR-06 | S-09 |
| FR-07 | Removed (insufficient client evidence) |
| FR-08 | S-12 |
| FR-09 | S-04, S-05, S-06 |
| FR-10 | S-06, S-07 |
| FR-11 | S-08 |
| FR-12 | S-02, S-06 |
| FR-13 | S-02, S-03, S-06 |
| FR-14 | S-10 |
| FR-15 | S-04, S-16 |
| FR-16 | S-04, S-07 |
| FR-17 | S-13 |
| FR-18 | S-14 |
| FR-19 | S-15 |

All 17 active functional requirements (FR-01, FR-03–FR-06, FR-08–FR-19) remain covered. FR-02 and FR-07 were removed by project owner authorization.

## 6. Non-functional requirements

| NFR | Target | Responsibility |
|---|---|---|
| NFR-01 | At least 95% of searches within 5 seconds | S-01, S-02 |
| NFR-02 | At least 99% successful supported offline opens while signed in | S-06 |
| NFR-03 | WCAG 2.2 AA | Every user-facing slice |
| NFR-04 | 100% qualifying refresh attempts for eligible online details older than 24 hours | S-03 |

Targets are not achieved until supported by measured evidence.

## 7. Accepted architecture

Preserve ADR-001 through ADR-005.

- Listings & Retrieval owns retailer-derived facts.
- Favourites & Sync owns favourite membership and pending removals.
- Outfit Management owns outfit composition.
- Shopping Checklist owns purchase-status records.
- Account & Security provides shared access context.
- Each protected owner enforces authorization.
- Currency & Budget owns conversion and budget evaluation.
- UI must not directly retrieve retailer information or become the sole security boundary.

## 8. Nine-step slice workflow

1. Select slice.
2. Load relevant context.
3. Define acceptance criteria and tests.
4. Classify HITL/AFK.
5. Implement.
6. Execute tests and checks.
7. Obtain human review.
8. Integrate accepted changes.
9. Update plan and evidence.

This workflow is test-driven where practical: define or trace acceptance criteria, write or refine the relevant tests, implement the smallest approved behavior, run focused checks, correct failures, and re-run relevant regression checks before human review.

On the shared PC, steps 1-9 are performed by one active operator. Record a Git status/diff checkpoint before step 5 and after step 9. A controlled handover must identify the active member, slice, starting revision, pre-existing changes, files touched, commands and actual results before the next member begins.

## 9. Status definitions

- Not Started
- In Progress
- Blocked
- Under Review
- Accepted
- Integrated

Only the human reviewer may authorize Accepted status.

## 10. Completion evidence

Every slice must record:
- Requirements and acceptance criteria.
- Relevant source documents.
- Test commands and actual outputs.
- Implementation changes.
- AI iterations and corrections.
- Human Accept/Revise/Reject decision.
- Integration evidence.
- Remaining blockers.

Batch completion requires all four slice reviews, integration evidence and a batch completion report.

## 11. Phase 01 implementation decisions and remaining gates

Approved for Phase 01:
- PostgreSQL remains the server database and existing Django database configuration is preserved.
- S-01 includes AI-assisted summarization; FR-02 clarification has been removed due to insufficient client evidence.
- S-02 uses Serper.dev with `gl=pk`, optional city targeting and Python extraction of available facts/image references from discovered retailer URLs.
- S-03 refreshes missing timestamps and timestamps older than 24 hours on eligible online detail views; failed attempts do not advance the successful timestamp.
- S-04 uses a custom Django user model, JWT API authentication, required email verification, email/password access, Google OAuth 2.0/OIDC, email recovery, guest browsing and backend authorization. Existing users link Google manually from authenticated Account Settings; matching emails never auto-link; verified Google sign-in may create a new account when no collision exists.
- S-02 uses only Serper's free allowance; credentials stay server-side, usage is reported when available, and live extraction from SAPPHIRE, Outfitters or Khaadi waits for separate approval.
- S-04 initially uses an existing SMTP account with environment-held credentials and console/in-memory email for automated tests; no paid transactional email provider is approved.
- Execution order is S-04 Foundation -> S-02 -> remaining S-04 -> S-01 -> S-03 -> Phase 01 integration; all 16 slices, four batches and Member A-D allocations remain unchanged.
- SAPPHIRE, Outfitters and Khaadi are approved retailer validation candidates. They are not authorized for live extraction until the owner grants a separate validation/extraction approval.
- S-02 uses `httpx` and `beautifulsoup4`; structured-data-first extraction; HTTPS/443-only validated URLs; SSRF revalidation; three redirects; 2 MiB responses; two worker retries for eligible transient failures; and the approved missing/conflicting-price, image and stock rules.
- Listing API pagination defaults to and is capped at 20 items. Initial Serper discovery uses `num=10`, `page=1`; these are separate pagination layers.
- The 10-second per-URL limit is a worker safety ceiling. The synchronous search retrieval budget is four seconds with no synchronous retry so the implementation does not silently contradict NFR-01's five-second end-to-end target.
- S-04 uses 10-minute access and 7-day refresh JWTs with rotation and blacklist-after-rotation. Reuse is rejected, but token-family compromise detection is not claimed. Logout-all-devices is deferred.
- Verification expires after 24 hours with a 60-second resend cooldown and five resends per email per hour. Password reset expires after one hour with five requests per email and twenty per IP per hour.
- Password-reset tokens are database-backed and single-use. A replacement revokes older unused reset tokens; a successful reset revokes all outstanding reset tokens and refresh tokens for the account.
- Google uses Credential Manager and backend `google-auth` verification; Android JWTs use AES-GCM with Android Keystore keys and local data is namespaced by immutable backend user ID.

Still unresolved or gated:
- AI summarization provider, privacy/data-sharing policy and exact output contract.
- Per-retailer permission, extraction feasibility, field completeness, rate/cost limits and source-specific behavior.
- Separate permission/access validation and live-extraction approval for each approved retailer candidate.
- NFR-01 test profile and measured evidence; approved limits are not proof of compliance.
- S-03 cross-process refresh deduplication (if multi-worker/multi-instance deployment is later approved; single-process deduplication, single-attempt recording, abandoned-attempt cleanup and deterministic NFR-04 fixture coverage 4/4 = 100.0% are implemented; live-source NFR-04 measurement remains gated on source approval, and AC-13.5 offline date viewing is deferred to S-06).
- Exact SMTP account configuration and Google OAuth client identifiers/secrets.
- Token-family compromise detection and family-wide descendant revocation are not implemented by the approved blacklist-only Phase 01 design.
- The shared PostgreSQL database already has Django built-in migrations applied. A human must approve a migration-safe reset/rebuild or another reviewed recovery procedure before the custom-user initial migration is generated or applied.
- Actual member-name mapping for Member A-D.
- Unrelated PRD open questions remain open unless separately approved.

## 12. Shared-PC change control

- One physical PC, one IDE, one repository, one shared environment and one shared PostgreSQL development database.
- Four contributors work through controlled sequential sessions; one active implementation operator/task at a time.
- No concurrent edits to shared files.
- Inspect and record pre-existing changes before work; never reset or clean another contributor's work.
- Create pre-slice and post-slice Git checkpoints using status, diff and current revision evidence.
- Attribute each change and test run to the active member and slice in the evidence log.
- Complete a written handover before another contributor or Codex task starts.
