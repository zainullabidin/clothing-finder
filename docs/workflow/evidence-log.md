# Clothing Finder — Workflow Evidence Log

Purpose: Record actual implementation and verification evidence.

Rule: Never replace missing evidence with assumptions or planned test results.

## 1. Project baseline

| Field | Value |
|---|---|
| Project | Clothing Finder |
| Repository | clothing-finder |
| Phase | Phase 01 |
| Baseline | D4 corrected 16-slice baseline |
| Accepted ADRs | ADR-001 through ADR-005 |
| Log status | Initialized |
| Development mode | One shared physical PC; sequential operators only |
| Shared environment | One IDE, repository, development environment and PostgreSQL development database |

## 2. Existing environment evidence

Previously reported checks, pending fresh reproduction:

| Check | Previously reported result |
|---|---|
| Python dependency check | No broken requirements found |
| Django system check | No issues |
| Django migration check | Passed |
| Git whitespace check | Passed |
| backend/.env ignore check | Confirmed ignored |
| PostgreSQL test database create/destroy | Completed |
| Android Gradle smoke build | Successful |
| Android Kotlin compilation | Successful |
| Android Compose smoke build | Successful |
| Android APK installation | Successful after emulator/storage issue |
| Actual Clothing Finder Android build | Not established by smoke-test evidence |

These records are historical reports, not proof of current feature acceptance.

Current Phase 01-A reconciliation evidence (26 November 2026):

| Check | Actual result |
|---|---|
| Branch/status inspection | `dev/zain`; existing modified and untracked files preserved |
| Django system check | Passed with no identified issues |
| Django test discovery | Zero tests found; `NO TESTS RAN` |
| Python dependency integrity | No broken installed requirements found |
| Android/Gradle inspection | Placeholder directories only; no Gradle project or Clothing Finder Android build |
| Secret ignore check | `backend/.env` ignored; `.env.example` intentionally available |
| Database configuration inspection | Existing Django configuration uses PostgreSQL; no migrations run |

These are repository/environment observations, not feature acceptance or NFR evidence.

## 2A. Phase 01 authentication decision evidence

Owner-approved documentation decisions recorded for S-04:

- Custom Django user model.
- JWT API authentication.
- Required email verification.
- Manual Google linking for existing users through authenticated Account Settings.
- No automatic linking based on matching email addresses.
- Verified Google sign-in may create a new account when no identity/account collision exists.
- At Phase 01-B, JWT timing/refresh/revocation, verification expiry and recovery limits were pending; Phase 01-C later resolves those defaults. Exact SMTP/OAuth configuration and remaining link-error presentation stay gated.

Evidence status: documentation decision only; no authentication code, dependency, migration, database table or test evidence exists yet.

## 2B. Phase 01-B operational decision evidence

Owner-approved documentation decisions:

- Initial real email uses an existing SMTP account; credentials stay in environment variables.
- Automated tests use console/in-memory email and send no real messages.
- No paid transactional email provider is approved initially.
- Serper use is limited to the free allowance; paid credits and automatic upgrades are prohibited without explicit owner approval.
- Serper credentials remain server-side; usage and remaining allowance are reported where available.
- Codex must propose a small representative Pakistani clothing-retailer sample with domains, discovery evidence, access status, extraction feasibility and limitations.
- Human approval is required before live extraction, and access restrictions must not be bypassed.

Evidence status: operating decisions only; no live Serper query, retailer extraction, SMTP message, dependency installation or implementation test has been executed.

## 2C. Phase 01-C approval and migration-gate evidence

Owner-approved documentation decisions recorded on 26 November 2026:

- Limited S-04 Foundation before S-02.
- Revised order: S-04 Foundation -> S-02 -> remaining S-04 -> S-01 -> S-03 -> Phase 01 integration.
- SAPPHIRE, Outfitters and Khaadi as validation candidates, with separate approval still required before live extraction.
- All Phase 01-C S-02 technical defaults and S-04 security defaults.
- Logout-all-devices deferred.
- Password-reset tokens are single-use; replacement revokes older unused reset tokens, and successful reset revokes all outstanding reset and refresh tokens for the account.
- Rotated refresh-token reuse is rejected through blacklisting; token-family compromise detection and descendant-family revocation are not claimed.
- S-02 supplies freshness metadata/contracts; S-03 owns refresh triggering and orchestration.

Read-only checks performed:

| Check | Command | Actual result |
|---|---|---|
| Project migration-file inventory | `find backend -path '*/migrations/*' -type f` with virtual-environment results distinguished | No project-authored migration files found |
| Configured PostgreSQL migration plan | `backend/.venv/bin/python backend/manage.py showmigrations --plan` | Applied: `contenttypes` 0001-0002, `auth` 0001-0012, `admin` 0001-0003 and `sessions` 0001 |

Migration safety conclusion: the shared database is not an untouched pre-migration database. No migration was generated or run during this audit. The S-04 Foundation is blocked until the owner approves a safe development-database reset/rebuild or another reviewed custom-user recovery procedure.

Evidence status: approvals and read-only inspection only. No application/test code, dependency, migration, database state, live retailer access, staging or commit evidence was created.

## 2D. Phase 01-C development database rebuild evidence

Date: 26 November 2026
Active operator: Codex, single authorized database-rebuild task
Starting branch/revision: `dev/zain` at `211c73615f22319934bcc4270a33b75f33265f55`

Owner authorization covered backup creation, restore verification, removal of the task-created verification database, and safe reset/rebuild of the exclusive disposable `clothing_finder` development database. Migration generation and execution were explicitly prohibited.

Pre-reset evidence:

- Configured and connected database: local PostgreSQL `clothing_finder`, port 5432, owner `clothing_finder`.
- Encoding/locale: `UTF8`, collation `C`, character classification `C`.
- Accessible non-system schemas: `public` only.
- No active Django server, PostgreSQL CLI client or other connection to `clothing_finder` was found.
- `clothing_finder_restore_check` did not exist.
- Counts matched the approved safety report: `auth_permission=24`, `django_content_type=6`, `django_migrations=18`; all seven other framework tables had zero rows. No application tables or user data existed.

Backup and restore verification:

- Backup: `/private/tmp/clothing-finder-db-backup/clothing_finder-20261126-043603.dump`
- File protection: mode `0600`; containing directory mode `0700`.
- Size: 30,505 bytes.
- SHA-256: `5d23416a7e55372bca1ad73d4b22ff722f139c9251c9b6d0f05a72b9c76feea2`.
- `pg_restore --list` succeeded; archive is PostgreSQL 17.12 custom format with 81 TOC entries.
- Restore into newly created `clothing_finder_restore_check` completed with `--exit-on-error`.
- Restored encoding/locale and every table count matched the original exactly.
- The task-created verification database was dropped after successful comparison and its absence was confirmed.

Reset/rebuild result:

- Dropped only `clothing_finder` after successful restore verification.
- Recreated it with owner `clothing_finder`, `UTF8` encoding, `C` collation and `C` character classification using `template0`.
- Django connected successfully.
- Post-reset non-system table count: zero.
- `backend/manage.py check`: passed with no issues.
- `backend/manage.py showmigrations --plan`: all 18 built-in Django migrations displayed as unapplied (`[ ]`).
- No `migrate`, `makemigrations` or schema-initializing command was run.

Recovery backup retention: keep the verified backup at the path above until the S-04 Foundation migration baseline receives human acceptance.

Remaining gate: the database reset blocker is resolved. S-04 Foundation application/test implementation, migration generation and migration execution remain unauthorized pending separate human approval.

## 3. Slice evidence template

Copy this section for every implementation attempt.

### Slice: S-XX — Name

- Assigned member:
- Current status:
- Date:
- Active operator/member:
- Starting branch/revision:
- Pre-existing working-tree changes:
- Requirements:
- Acceptance criteria:
- Source documents loaded:
- Dependencies:
- HITL/AFK classification:
- Approval gates:

#### Implementation
- Files inspected:
- Files created:
- Files modified:
- Implementation summary:

#### Tests
| Test | Command | Expected result | Actual result |
|---|---|---|---|
| | | | |

#### Verification
- Build:
- Unit tests:
- Integration tests:
- Edge cases:
- Security checks:
- Accessibility checks:
- Performance checks:

#### Review
- Reviewer:
- Decision: ACCEPT / REVISE / REJECT
- Reason:
- Required corrections:

#### Integration
- Integrated:
- Commit:
- Branch:
- Integration checks:
- Evidence references:

#### Shared-PC handover
- Ending Git status:
- Files intentionally left uncommitted:
- Next operator:
- Handover notes:
- Concurrent edits confirmed absent:

#### Outstanding work
- Blockers:
- Unresolved decisions:
- Follow-up actions:

## 4. Batch completion report

- Batch:
- Four assigned slices:
- Acceptance status:
- Test evidence:
- Integration status:
- Human decisions:
- Unresolved blockers:
- Group Contribution Log updated:
- Master plan version:

## 5. Evidence integrity

1. Record exact commands.
2. Record actual outputs and failures.
3. Identify smoke tests separately from application tests.
4. Never report an unexecuted test as passed.
5. Record environment limitations.
6. Preserve failed test history when a correction is made.
7. Link evidence to the relevant slice and commit.
8. Use one active operator/task at a time and record controlled handovers.
9. Record Git status and diff checkpoints before and after each slice.
