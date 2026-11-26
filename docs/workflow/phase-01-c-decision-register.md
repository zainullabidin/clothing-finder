# Phase 01-C Decision Register and S-04 Foundation Gate

Date: 26 November 2026
Branch: `dev/zain`
Status: Owner decisions recorded; implementation not authorized

## 1. Final owner approvals

- Limited S-04 Foundation before S-02.
- Execution order: S-04 Foundation -> S-02 -> remaining S-04 -> S-01 -> S-03 -> Phase 01 integration.
- SAPPHIRE, Outfitters and Khaadi as retailer validation candidates.
- All S-02 technical defaults and S-04 security defaults from the Phase 01-C decision package.
- Logout-all-devices deferred.
- PostgreSQL, existing SMTP, Serper free allowance, custom user, JWT, required email verification, manual Google linking, shared-PC sequential work and mandatory TDD remain in force.

The 16 slices, four batches, Member A-D allocations and ADR-001 through ADR-005 remain unchanged.

## 2. Reconciled implementation details

### S-02

- Listing API pagination: `page_size=20` by default and maximum.
- Serper discovery: `num=10`, `page=1` initially, with no speculative pagination. This is provider discovery pagination, not API result pagination.
- Controlled worker retrieval: 3-second connect timeout, 7-second read/write/pool timeout, 10-second per-URL safety ceiling and two retries for eligible transient failures.
- Retry only timeouts, connection failures, `429`, `502`, `503` and `504`, using 0.5-second then 1-second backoff and a bounded `Retry-After`. Do not retry permanent client errors.
- Permit at most two concurrent requests per retailer and four globally. Accept HTML/XHTML only, use an honest project user agent, follow at most three redirects and cap the response at 2 MiB.
- Validate HTTPS/443 targets and every redirect against embedded credentials, IP literals, private/loopback/link-local/multicast/reserved/unspecified addresses and unapproved hosts. Production deployment also needs controlled egress because DNS pre-checks alone do not eliminate rebinding risk.
- User-facing synchronous retrieval: four-second retrieval budget and no synchronous retry. It may return truthful cached/partial eligible results and defer remaining work. NFR-01 remains unproven until measured end-to-end.
- S-02 stores `last_successful_source_check_at` and source-check attempts. S-03 implements missing/older-than-24-hours detail-view triggers and refresh orchestration.
- Extract JSON-LD first, then product/Open Graph metadata, then semantic HTML. Use `httpx`, `beautifulsoup4` and Python standard-library parsing; no browser automation initially.
- Missing price is null/unavailable, never zero. A missing or broken image makes a listing ineligible. Unverified stock is `UNKNOWN`/`NA`; `OUT_OF_STOCK` requires an explicit source statement. Conflicting observations are retained with provenance and exposed as conflicts rather than silently resolved. Explicit current/original sale prices are not a conflict.
- The approved contract uses `RetailerSource`, `Listing`, `PurchaseRoute`, `ListingFact` and `SourceCheckAttempt`, with public list/detail endpoints under `/api/v1/listings`. Raw HTML, secrets and internal network details are not exposed or persisted by default.

### S-04

- Access JWT: 10 minutes. Refresh JWT: 7 days. Rotation and blacklist-after-rotation enabled.
- Use `djangorestframework-simplejwt[crypto]`, HS256 and a dedicated environment-held JWT signing key for the single backend.
- A reused rotated refresh token is rejected. This does not detect a stolen-token family, identify descendants or revoke the whole family; Phase 01 makes no such claim.
- Logout blacklists the supplied refresh token and removes local credentials. Logout-all-devices is deferred.
- Verification: 24-hour expiry, 60-second resend cooldown, five requests per email per hour.
- Password reset: one-hour expiry, five requests per email and twenty per IP per hour. Tokens are database-backed and single-use. Issuing a replacement revokes all older unused reset tokens for the user. Successful reset revokes all outstanding reset tokens and refresh tokens for the user.
- Registration, verification resend and password recovery use enumeration-resistant responses. The existing SMTP account delivers real mail; automated tests use console/in-memory email only.
- Google: Android Credential Manager plus backend `google-auth` verification; manual linking and no email auto-link remain mandatory.
- Google requests only `openid email profile`; the backend verifies signature, audience, issuer, expiry and verified-email state and keys external identity by Google `sub`.
- Android: AES-GCM using an Android Keystore key; Room/cache data namespaced by immutable backend user ID.

## 3. Shared-database migration gate — reset completed

Repository inspection found no project-authored migration files. A read-only `showmigrations --plan` query against the configured PostgreSQL database showed these migrations already applied:

- `contenttypes` 0001-0002
- `auth` 0001-0012
- `admin` 0001-0003
- `sessions` 0001

The owner subsequently confirmed the database was exclusive and disposable and authorized backup, restore verification, temporary-database cleanup and reset/rebuild. On 26 November 2026 the approved procedure completed successfully:

- Verified backup: `/private/tmp/clothing-finder-db-backup/clothing_finder-20261126-043603.dump`
- SHA-256: `5d23416a7e55372bca1ad73d4b22ff722f139c9251c9b6d0f05a72b9c76feea2`
- Restore verification matched every original table count and locale property.
- The temporary verification database was removed.
- `clothing_finder` was recreated with its original owner, `UTF8` encoding, `C` collation and `C` character classification.
- The rebuilt database has zero non-system tables, and every Django migration is unapplied.

The database reset blocker is resolved. The backup must be retained until the S-04 Foundation migration baseline receives human acceptance. Migration generation and execution remain unauthorized.

## 4. Proposed baseline Git checkpoint

Do not stage or commit until human approval.

### Existing Django scaffold proposed for the baseline

- `backend/manage.py`
- `backend/config/__init__.py`
- `backend/config/asgi.py`
- `backend/config/settings.py`
- `backend/config/urls.py`
- `backend/config/wsgi.py`
- `backend/requirements.txt`
- `backend/.env.example`
- `.gitignore`, after confirming the current secret/build ignore rules are intended

The real `backend/.env` remains ignored and must never enter Git.

### Approved documentation proposed for the baseline

- `AGENTS.md`
- `plan.md`
- `docs/requirements/PRD.md`
- `docs/architecture/architecture.md`
- `docs/architecture/ADRs/ADR-001-architecture-style.md` through `ADR-005-module-interfaces-and-data-ownership.md`
- `docs/architecture/diagrams/architecture-diagram.png`
- `docs/architecture/diagrams/architecture-diagram.svg`
- `docs/workflow/phase-01-hitl-afk.md`
- `docs/workflow/shared-pc-development-workflow.md`
- `docs/workflow/evidence-log.md`
- `docs/workflow/plan-history.md`
- this decision register
- approved project/source-reference documents under `docs/project/`

### Other pre-existing state requiring owner attribution

- `.gitignore` and `AGENTS.md` are tracked empty-file placeholders that now contain baseline content; their full additions must be reviewed before checkpointing.
- Android and backend app-directory `.gitkeep` placeholders are already tracked; no new staging decision is required for them.
- `README.md` is tracked and unchanged; it needs no checkpoint change.

Recommended checkpoint procedure: review the complete diff, confirm no secret is present, stage only the explicit baseline list, inspect `git diff --cached`, run documentation checks and non-migrating Django checks, then request a named human commit. Do not combine later S-04 implementation with this baseline checkpoint.

## 5. S-04 Foundation TDD execution plan

### Scope and traceability

- PRD FR-09; AC-09.8, AC-09.13, AC-09.14 and AC-09.15.
- ADR-004 shared Account & Security boundary and Phase 01-C limited-foundation amendment.
- `plan.md` S-04 Foundation and shared-PC workflow.

Excluded: JWT, SMTP delivery, verification-email token flow, Google OAuth/OIDC, Android authentication/storage, favourites, deletion and unrelated authorization endpoints.

### Expected files

Production files, after authorization:

- `backend/apps/accounts/__init__.py`
- `backend/apps/accounts/apps.py`
- `backend/apps/accounts/models.py`
- `backend/apps/accounts/managers.py`
- `backend/apps/accounts/migrations/__init__.py`
- `backend/config/settings.py`

Test files, written first:

- `backend/apps/accounts/tests/__init__.py`
- `backend/apps/accounts/tests/test_user_model.py`
- `backend/apps/accounts/tests/test_user_manager.py`
- `backend/apps/accounts/tests/test_settings.py`

The generated `backend/apps/accounts/migrations/0001_initial.py` is expected only after RED tests and after the database reset/recovery gate is approved. Inspect it before execution.

### RED tests

| Ref | Test | Expected RED reason |
|---|---|---|
| AC-09.14 | `AUTH_USER_MODEL == "accounts.User"` | Setting/app/model absent |
| AC-09.8 | Manager creates a user from normalized mixed-case/whitespace email | Manager/model absent |
| AC-09.13 | Normalized duplicate email is rejected by database constraint | Model/constraint absent |
| AC-09.8 | `create_user` requires email | Manager absent or wrong validation |
| AC-09.8 | `create_superuser` sets staff/superuser flags and rejects false flags | Manager absent |
| AC-09.14 | User has no username identity requirement | Custom model absent |
| AC-09.8 | `set_password` stores a hash and `check_password` succeeds | Custom model absent |
| AC-09.15 | New password user starts with `email_verified_at=None` | Field/model absent |
| AC-09.15 | Verification state derives from a non-null timestamp | Field/model absent |
| Security | Email lookup is case-insensitive through canonical normalization | Manager/model absent |

Exact RED commands from repository root:

```text
backend/.venv/bin/python backend/manage.py test apps.accounts.tests.test_settings -v 2
backend/.venv/bin/python backend/manage.py test apps.accounts.tests.test_user_manager -v 2
backend/.venv/bin/python backend/manage.py test apps.accounts.tests.test_user_model -v 2
backend/.venv/bin/python backend/manage.py test apps.accounts.tests -v 2
```

The first RED run may fail during app import because `accounts.User` does not exist. That is acceptable RED evidence; do not weaken the test merely to obtain a different failure.

### Minimal GREEN plan

1. Create the `accounts` Django app package without authentication endpoints.
2. Implement `UserManager` based on `BaseUserManager`; strip surrounding whitespace and canonicalize the full email to lowercase for the project identity rule.
3. Implement `User` using `AbstractUser`, remove `username`, make email unique, set `USERNAME_FIELD = "email"`, and add nullable `email_verified_at`.
4. Delegate passwords exclusively to Django `set_password` and configured hashers.
5. Register `apps.accounts` and set `AUTH_USER_MODEL = "accounts.User"`.
6. Make focused tests GREEN without JWT, serializers, views, SMTP, Google or Android code.
7. Generate the initial migration only after separate migration authorization; inspect dependencies and operations before applying it.

### Migration safety verification

Before migration generation:

```text
git status --short
backend/.venv/bin/python backend/manage.py showmigrations --plan
backend/.venv/bin/python backend/manage.py check
```

After an owner-approved database reset/rebuild, but before applying migrations:

```text
backend/.venv/bin/python backend/manage.py makemigrations accounts --dry-run --verbosity 3
backend/.venv/bin/python backend/manage.py makemigrations --check --dry-run
backend/.venv/bin/python backend/manage.py migrate --plan
```

Migration creation and execution require separate authorization. Confirm that planned `accounts.0001_initial` creates the custom user before `admin` dependencies are applied. Never fake/unapply built-in migrations against an existing schema.

### Regression commands

```text
backend/.venv/bin/python backend/manage.py check
backend/.venv/bin/python backend/manage.py test apps.accounts.tests -v 2
backend/.venv/bin/python backend/manage.py test -v 2
backend/.venv/bin/python -m pip check
git diff --check
```

### Human acceptance checklist

- [ ] Scope contains only the approved foundation.
- [ ] Email is the unique normalized identity and no username is required.
- [ ] Duplicate case variants cannot create separate accounts.
- [ ] Django password hashing is used; no plaintext password is stored or logged.
- [ ] New password users are unverified.
- [ ] `AUTH_USER_MODEL` points to the custom user.
- [ ] RED and GREEN outputs are recorded truthfully.
- [ ] Initial migration is reviewed and compatible with an approved clean database baseline.
- [ ] No JWT, Google, SMTP or Android authentication code was introduced.
- [ ] No unrelated file was changed.
- [ ] Human reviewer records ACCEPT, REVISE or REJECT before S-02 begins.

## 6. Implementation authorization required

The database reset authorization has been executed successfully. The remaining approvals are:

1. Foundation authorization: authorize creation of the RED tests and minimal S-04 Foundation application code.
2. Migration-generation authorization: separately authorize creation and review of `accounts.0001_initial` after the model tests reach the approved point.
3. Migration-execution authorization: separately authorize applying the reviewed migration plan to the clean development database.
