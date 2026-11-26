# Clothing Finder — Master Plan History

## Version 1.0 — Initial repository transfer

Date: 25 November 2026
Source: D4 corrected 16-slice implementation baseline, 15 November 2026.

Changes:
- Transferred the 16-slice register.
- Preserved four batches.
- Preserved Member A-D allocation.
- Recorded cross-slice dependencies and execution order.
- Recorded FR-01 through FR-19 ownership.
- Recorded NFR-01 through NFR-04 targets.
- Preserved accepted ADR-001 through ADR-005.
- Recorded HITL/AFK policy reference.
- Established slice status and evidence requirements.

This entry records documentation initialization, not feature implementation or slice acceptance.

## Future change record template

### Version X.Y

- Date:
- Requested by:
- Changed by:
- Reason:
- Affected slices:
- Affected FR/AC:
- Affected NFR:
- Affected ADR:
- Previous behavior:
- Proposed change:
- Human approval:
- Approval evidence:
- Test impact:
- Migration/integration impact:
- Git commit:

No change to accepted architectural decisions is effective without the required human approval.

## Version 1.1 — Phase 01-A reconciliation

Date: 26 November 2026
Requested by: Project owner
Changed by: Codex documentation reconciliation; pending human review
Reason: Reconcile confirmed Phase 01 decisions and the team's single-PC operating model without implementing features.

Changes:
- Corrected the approved server database from MySQL to the existing PostgreSQL configuration.
- Recorded S-01 AI-assisted summarization while preserving FR-02's client-evidence condition.
- Recorded S-02 Serper.dev `gl=pk`, optional city targeting and Python URL-processing direction while retaining retailer permission/feasibility gates.
- Resolved missing `last_successful_source_check_at` behavior for S-03: attempt refresh; failed attempts do not advance it.
- Recorded S-04 email/password, Google OAuth 2.0/OIDC, email recovery, guest, backend authorization, safe linking and account-isolation scope.
- Preserved the 16 slices, four batches, Member A-D allocation and Phase 01 order.
- Added the shared-PC sequential-operator workflow, Git checkpoints, evidence ownership and controlled handovers.
- Preserved all unrelated open questions and all five accepted logical ADRs; ADR-002 and ADR-004 received scoped Phase 01 implementation amendments.

Human review: Pending
Implementation impact: Documentation/configuration reconciliation only; no application behavior, dependency, database or migration change.

## Version 1.2 — Phase 01 authentication decisions

Date: 26 November 2026
Requested by: Project owner
Changed by: Codex documentation update; pending human review
Affected slice: S-04
Affected requirements: FR-09 foundation; AC-09.8–AC-09.18
Affected ADR: ADR-004 scoped implementation amendment; accepted logical boundary unchanged

Changes:
- Approved a custom Django user model before the first project migration.
- Approved JWT API authentication.
- Required email verification.
- Required existing users to authenticate and link Google manually through Account Settings.
- Prohibited automatic linking based on matching email addresses.
- Allowed new account creation through verified Google sign-in when no identity/account collision exists.
- Retained JWT lifetime/refresh/revocation, email provider, verification expiry, recovery limits and remaining linking details as implementation decisions requiring recommendations or approval.

Human review: Pending
Implementation impact: Documentation only; no code, dependency, migration, database, staging or commit action.

## Version 1.4 — Phase 01-C approvals and implementation gate

Date: 26 November 2026
Requested by: Project owner
Changed by: Codex documentation update; pending human review
Affected slices: S-02, S-03, S-04 and Phase 01 integration sequencing
Affected requirements: FR-04, FR-09, FR-10, FR-12, FR-13, FR-16; NFR-01, NFR-04
Affected ADRs: scoped implementation amendments to ADR-002 and ADR-004; accepted logical decisions unchanged

Changes:
- Approved a limited S-04 custom-user foundation before S-02.
- Recorded the order S-04 Foundation -> S-02 -> remaining S-04 -> S-01 -> S-03 -> Phase 01 integration.
- Preserved all 16 slices, four batches, Member A-D allocations and accepted ADRs.
- Approved SAPPHIRE, Outfitters and Khaadi as validation candidates while preserving separate live-extraction approval.
- Approved all Phase 01-C S-02 and S-04 defaults and deferred logout-all-devices.
- Reconciled listing API pagination (default/max 20) with initial Serper discovery (`num=10`, `page=1`).
- Restricted synchronous retrieval to four seconds with no retry; retained 10-second/two-retry limits only for controlled worker retrieval so NFR-01 is not silently contradicted.
- Kept freshness triggers/orchestration in S-03 while S-02 supplies shared timestamps and attempt contracts.
- Defined password-reset supersession, single-use and post-success revocation behavior.
- Distinguished rotated-token reuse rejection from unimplemented token-family compromise detection.
- Verified read-only that Django built-in migrations are already applied to the shared PostgreSQL database; recorded the resulting custom-user migration blocker.

Implementation impact: documentation and planning only. No code, test, dependency, migration or database change was made.
Human review: Pending

## Version 1.5 — Authorized development database rebuild

Date: 26 November 2026
Requested and authorized by: Project owner
Changed by: Codex database operation and evidence update; pending human review
Affected slice: S-04 Foundation readiness
Affected files: workflow evidence only

Changes:
- Confirmed the shared PostgreSQL database was exclusive, disposable and contained only reproducible Django framework metadata.
- Created a protected custom-format backup and recorded its SHA-256 checksum.
- Restored the archive into a newly created verification database and matched every table count and locale property exactly.
- Removed only the task-created verification database after successful verification.
- Dropped and recreated only `clothing_finder`, preserving owner, UTF-8 encoding and C locale properties.
- Verified the rebuilt database contains no application or framework tables and all Django migrations are unapplied.
- Preserved the verified recovery backup outside the repository.

Restrictions honored: no migration generation/execution, application/test code, dependencies, unrelated databases, server-wide configuration, staging, commit, retailer access or Serper use.

Human review: Pending
Implementation impact: the migration-state blocker is resolved; S-04 Foundation code/tests and all migration actions remain separately gated.

## Version 1.3 — Phase 01-B operational decisions

Date: 26 November 2026
Requested by: Project owner
Changed by: Codex documentation update; pending human review
Affected slices: S-02, S-04
Affected requirements: FR-04/FR-12/FR-13 and FR-09 foundation
Affected ADRs: ADR-002 and ADR-004 scoped operating amendments; logical boundaries unchanged

Changes:
- Approved an existing SMTP account for initial real email, with credentials in environment variables.
- Required console/in-memory email for automated tests and prohibited a paid transactional email provider initially.
- Limited Serper to its free allowance; prohibited paid credits, automatic upgrades and paid usage without explicit owner approval.
- Required server-side Serper credentials and usage/allowance reporting where available.
- Required Codex to propose a small representative Pakistani retailer sample with domains, discovery evidence, access status, feasibility and limitations.
- Required human approval before live extraction and prohibited bypassing access restrictions.

Still pending:
- Exact SMTP account/configuration, verification expiry/resend behavior and recovery limits.
- Proposed retailer sample and per-retailer live-extraction approval.
- Extraction dependencies, timeouts/retries and source-specific contracts.

Human review: Pending
Implementation impact: Documentation only; no code, dependency, migration, database, staging or commit action.
