# Clothing Finder — Repository Instructions for AI Coding Agents

## 1. Authority and source hierarchy

Before any implementation, inspect:

1. `docs/requirements/PRD.md`
2. `docs/architecture/architecture.md`
3. `docs/architecture/ADRs/ADR-001-architecture-style.md`
4. `docs/architecture/ADRs/ADR-002-external-retrieval-and-freshness.md`
5. `docs/architecture/ADRs/ADR-003-offline-storage-and-sync.md`
6. `docs/architecture/ADRs/ADR-004-authentication-and-account-deletion.md`
7. `docs/architecture/ADRs/ADR-005-module-interfaces-and-data-ownership.md`
8. `plan.md`
9. `docs/workflow/phase-01-hitl-afk.md`
10. `docs/workflow/evidence-log.md`
11. `docs/workflow/shared-pc-development-workflow.md`

Inspect relevant existing implementation before proposing modifications.

The PRD and accepted ADRs are authoritative. The plan organizes delivery but does not override them.

If documents conflict, identify the exact conflict and request human resolution. Do not silently reconcile source discrepancies.

## 2. Approved technology baseline

- Android only.
- Kotlin and Jetpack Compose.
- Django REST Framework.
- PostgreSQL server database, shared by the team on the single development machine.
- Room local database.
- WorkManager for background execution.
- Locally hosted backend for demonstration.
- GitHub for version control.
- Serper.dev as the approved SERP discovery provider.
- Serper.dev requests use Pakistan geographic targeting (`gl=pk`) and may include an optional user-selected city location.
- Python performs approved extraction processing for discovered retailer URLs; retailer permission and technical feasibility remain per-source HITL gates.
- Frankfurter v2 for currency conversion.

These selections do not authorize changes to the logical architecture.

## 3. Architectural invariants

Preserve ADR-001 through ADR-005.

- No forced microservices or package-per-slice architecture.
- The team uses one physical development PC, one IDE, one repository and one shared development environment.
- Implementation work is sequential: one active operator/task at a time, with no concurrent edits to shared files.
- Listings & Retrieval centrally owns retailer-derived facts.
- Search, Comparison and Outfit modules must not independently retrieve retailer data.
- Favourites & Sync owns favourite membership and pending removals.
- Outfit Management owns outfit composition.
- Shopping Checklist owns purchase-status records.
- Account & Security provides shared access context.
- Each protected owner enforces its own authorization.
- Currency & Budget owns conversion and budget evaluation.
- UI is not the sole security boundary.

Do not introduce new services, ownership transfers, dependencies or data stores without approval.

## 4. Implementation workflow

For every slice:

1. Select the slice and identify its FRs and ACs.
2. Load relevant PRD, ADR, architecture and existing code.
3. Define testable acceptance criteria.
4. Classify HITL/AFK.
5. Implement the smallest approved vertical slice.
6. Run tests and relevant checks.
7. Present actual results for human review.
8. Integrate only after approval.
9. Update `plan.md`, evidence log and plan history.

Use test-driven development where practical:
- Define expected behavior.
- Write or update tests.
- Implement.
- Run tests.
- Correct failures.
- Re-run relevant regression checks.

## 5. Approval boundaries

Stop before:
- Changing accepted ADRs.
- Selecting unapproved technologies.
- Changing security or authorization policies.
- Making new external-source or data-access decisions.
- Inventing sync-conflict behavior or changing the approved missing-timestamp refresh rule.
- Making privacy, retention or deletion guarantees.
- Activating conditional client features without evidence.
- Expanding approved scope.

Present the issue, affected requirements, alternatives and trade-offs.

## 6. Conditional features

- FR-02 remains conditional on identifiable client evidence.
- FR-07 remains conditional on identifiable client evidence.
- FR-03.6 must be respected when complete outfit suggestions are enabled.
- Do not represent a conditional feature as approved merely because a slice exists for it.

## 7. External retrieval and data integrity

- Serper.dev is approved for SERP discovery.
- Discovery requests use `gl=pk`; optional city targeting must preserve the user's selected location without inventing one.
- Python may extract available product facts and image references from discovered retailer URLs only where access is permissible and feasible.
- It is not proof of retailer-detail extraction feasibility.
- Use only Serper's free allowance unless the project owner explicitly approves paid usage. Do not purchase credits, enable automatic upgrades or incur paid usage by default.
- Keep Serper credentials server-side and outside source control, Android code, logs and API responses.
- Record Serper usage and remaining allowance when the provider exposes those values.
- Before live retailer extraction, propose a small representative Pakistani clothing-retailer sample with domains, Serper discovery evidence, access status, extraction feasibility and known limitations.
- Human approval is required before live extraction from any proposed sample retailer.
- Validate access permissions, fields, images, stock, links, cost and performance.
- Do not fabricate retailer facts, stock or source timestamps.
- Do not claim an external destination opened successfully without evidence.
- Preserve source currency and timestamp information where available.
- A missing `last_successful_source_check_at` triggers a refresh attempt on an eligible online detail view.
- A failed refresh never advances `last_successful_source_check_at`.

## 7A. Phase 01 approved account access

- Use a custom Django user model from the first project migration.
- Use JWT for backend API authentication.
- Support email/password registration and login.
- Require email verification; never treat an unverified address as verified.
- Support Google Sign-in through OAuth 2.0 / OpenID Connect.
- Support email password recovery.
- Preserve guest browsing.
- Enforce authorization in the backend responsibility that owns each protected operation.
- Existing users may link Google only manually from Account Settings after authenticating to the existing account and completing verified Google sign-in.
- A matching email address must never automatically link an existing account.
- A new user may create an account through verified Google sign-in when the Google identity is not already linked and the flow does not collide with an existing account.
- Preserve account isolation across users and sign-in methods.
- Keep authentication self-managed and simple within Account & Security; do not introduce a hosted authentication platform without approval.
- Use an existing owner-approved SMTP account for initial email delivery; do not introduce a paid transactional email provider initially.
- Keep SMTP credentials in environment variables and never expose them in code, logs or API responses.
- Use Django console or in-memory email backends for automated tests; tests must not send real email.
- Phase 01-C fixes JWT lifetimes, rotation/blacklisting, verification/recovery limits, Google verification approach and Android isolation defaults as recorded below. Exact SMTP and OAuth client configuration remain deployment inputs; token-family compromise detection is not part of the approved Phase 01 design.

## 7C. Phase 01-C approved implementation defaults

- Execute Phase 01 in this order: limited S-04 Foundation, S-02, remaining S-04, S-01, S-03, then Phase 01 integration.
- Limit the S-04 Foundation unit to the custom Django user model, normalized unique email identity, custom manager, Django password hashing, email-verification state, `AUTH_USER_MODEL` and initial-migration readiness. JWT, Google, SMTP and Android authentication remain outside that unit.
- SAPPHIRE (`pk.sapphireonline.pk`), Outfitters (`outfitters.com.pk`) and Khaadi (`pk.khaadi.com`/`khaadi.com`) are approved validation candidates, not approved extraction targets. Separate human approval is still required before live extraction, and access restrictions must not be bypassed.
- Use the Phase 01-C S-02 defaults: `httpx` plus `beautifulsoup4`, JSON-LD then metadata then semantic-HTML extraction, HTTPS/443-only validated targets, SSRF checks on every redirect, at most three redirects, a 2 MiB response cap, bounded concurrency and truthful missing/conflicting-data handling.
- Distinguish API pagination from Serper discovery: listing API `page_size` defaults to 20 and is capped at 20; the initial Serper request uses `num=10`, `page=1`, with no speculative pagination.
- The 10-second per-URL fetch ceiling is a worker safety limit, not permission to violate NFR-01. User-facing search retrieval gets at most four seconds and performs no synchronous retry; partial/cached truthful results may be returned while remaining eligible work is deferred. NFR-01 still requires measured evidence.
- S-02 defines and stores `last_successful_source_check_at` and source-check attempt metadata. S-03 owns the missing/older-than-24-hours detail-view trigger and refresh orchestration.
- Use 10-minute JWT access tokens and 7-day refresh tokens with rotation and used-token blacklisting. Reuse of a rotated token is rejected; Phase 01 does not claim token-family compromise detection or descendant-family revocation.
- Logout blacklists the supplied refresh token and clears local credentials. Logout-all-devices is deferred.
- Email verification expires after 24 hours; resend has a 60-second cooldown and a maximum of five requests per email per hour.
- Password reset expires after one hour and is limited to five requests per email and twenty per IP per hour. Reset tokens are single-use; issuing a replacement revokes older unused reset tokens, and successful reset revokes all outstanding reset tokens and refresh tokens for that account.
- Google uses Android Credential Manager and backend `google-auth` ID-token verification. Android tokens use AES-GCM with an Android Keystore key, and account data is isolated by immutable backend user ID.
- The shared PostgreSQL database already contains applied Django built-in migrations. Do not generate or apply the custom-user migration until a human approves a migration-safe development-database reset/rebuild or another reviewed recovery procedure.

## 7B. Shared-PC execution workflow

- Four contributors share one physical PC, one IDE, one repository, one Python/Android environment and one PostgreSQL development database.
- Only one member or Codex implementation task may actively change the repository at a time.
- Create a Git status/diff checkpoint before and after every slice or controlled handover.
- Record the active member, slice, starting revision, pre-existing changes, files touched, commands run, results and handover state in the evidence log.
- Do not edit shared files concurrently or begin a new operator session until the previous operator records a clean handover.
- Do not reset, clean, discard or overwrite another member's uncommitted changes.

## 8. Offline, synchronization and account safety

- Preserve signed-in offline access requirements.
- Logout blocks account-associated cached access but is not itself deletion.
- Completed account deletion must follow approved deletion scope.
- Pending favourite synchronization must not recreate deleted-account data.
- WorkManager does not independently solve synchronization ordering.
- Unresolved clock-order cases require human review.
- Never weaken authorization to make a test pass.

## 9. Code and repository safety

- Inspect `git status` before editing.
- Do not overwrite unrelated user changes.
- Do not expose, print or commit secrets.
- Never modify `.env` without explicit authorization.
- Do not delete existing data or migrations without approval.
- Avoid unrelated refactoring.
- Keep changes scoped to the selected slice.
- Do not silently modify dependencies or technology versions.

## 10. Testing and reporting

Report:
- Files inspected.
- Files created or changed.
- Commands actually executed.
- Actual test results.
- Failures and corrections.
- Remaining blockers.
- Human approval required.
- Git status and commit information, if applicable.

Distinguish:
- Environment smoke tests.
- Unit tests.
- Integration tests.
- End-to-end tests.
- Production or deployment validation.

Never claim a feature is complete based only on a successful build.

## 11. Status control

Allowed slice statuses:
- Not Started
- In Progress
- Blocked
- Under Review
- Accepted
- Integrated

AI agents may recommend acceptance but cannot authorize it.

Only the human reviewer can mark a slice Accepted.

## 12. Communication

Be concise and evidence-based.
Do not assume missing decisions.
Ask one focused question when blocked.
Never implement an unresolved architectural choice as a default.
