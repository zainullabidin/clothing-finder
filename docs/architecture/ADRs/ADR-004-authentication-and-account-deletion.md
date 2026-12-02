# ADR-004: Use a Shared Logical Security Boundary with Module-Level Authorization

- **Status:** Accepted — approved by Abdullah and broader team (team approval reported by Abdullah on 8 November 2026)
- **Date:** 2026-11-08
- **Project:** Clothing Finder for Pakistan
- **Related drivers:** ASR-04, ASR-02, ASR-03; FR-09, FR-10, FR-11, FR-15, FR-16; CON-07; OQ-06, OQ-07, OQ-08

## Context

Public browsing is allowed (FR-09/BR-02), while saving favourites and submitting inaccurate-listing reports require authentication. Offline account-associated favourites/results are available only when signed in, and logout must block their access until reauthentication (FR-10). After completed account deletion, required local account data/cache and session tokens must be cleared immediately (FR-16). We need consistent security without mistakenly forcing login before all features.

## Options considered

1. **Independent security logic in each module:** feature-specific flexibility; repetitive checks and inconsistent session/logout/deletion rules.
2. **Shared logical authentication/session boundary with authorization at owning modules (recommended):** consistent identity state and coordinated logout/deletion while data owners enforce their own protected operations; requires interfaces and coordination.
3. **Delegate all security to an external identity provider:** may supply established authentication capabilities; provider dependence does not secure local caches or replace application-specific authorization and deletion coordination.

## Decision

**Selected Option B.** A shared logical Account/Security responsibility manages session/authentication state, common access-control context, logout coordination and account-deletion orchestration. Individual owning responsibilities still authorize their protected actions and data access; a UI login screen alone is not an access-control check. **Public clothing browsing remains available without login**. On logout, account-associated local information is inaccessible through the app until reauthentication, without mandatory deletion. On completed deletion, each relevant local owner must clear specified saved data, cached results, favourites and tokens; orchestration must not claim remote/backups/third-party deletion not approved in the PRD.

### Phase 01 implementation amendment — 26 November 2026

The project owner approved email/password registration and login, Google Sign-in through OAuth 2.0/OpenID Connect, email password recovery, guest browsing, backend-enforced authorization, safe account linking and account isolation. These capabilities remain inside the shared Account & Security boundary and do not weaken authorization at each owning responsibility.

The project owner subsequently approved a custom Django user model, JWT API authentication and required email verification. Existing users may link Google only manually from Account Settings after authenticating to the existing account and completing verified Google sign-in. Matching email addresses must never automatically link existing accounts. New users may create accounts through verified Google sign-in when the identity is not already linked and no existing-account collision exists.

At the Phase 01 implementation amendment, these technical defaults remained open; the later Phase 01-C amendment resolves JWT lifetimes/rotation/blacklisting, verification/recovery limits, Google verification approach and Android storage/isolation defaults. Exact SMTP/OAuth configuration, token-family compromise detection, deletion transaction/failure semantics, remote retention and report-receiving workflow remain open. Authentication remains simple and self-managed inside Account & Security; no hosted authentication platform is approved.

### Phase 01-B email operating amendment — 26 November 2026

Initial real email delivery uses an existing SMTP account. SMTP credentials remain in environment variables and must not appear in source, logs or API responses. Automated tests use Django console or in-memory email backends and must not send real email. No paid transactional email provider is approved initially. Exact SMTP account/configuration remains a deployment input; Phase 01-C below resolves verification expiry, resend behavior and recovery limits.

### Phase 01-C approved security defaults — 26 November 2026

- Use 10-minute access and 7-day refresh JWTs with refresh rotation and blacklist-after-rotation. Reuse of a rotated refresh token is rejected; this does not provide or claim token-family compromise detection or descendant-family revocation.
- Logout blacklists the submitted refresh token and removes local credentials. Logout-all-devices is deferred.
- Verification expires after 24 hours; resend uses a 60-second cooldown and five requests per email per hour.
- Password reset expires after one hour and is limited to five requests per email and twenty per IP per hour. Tokens are database-backed and single-use; issuing a replacement revokes older unused reset tokens, and successful reset revokes all outstanding reset and refresh tokens for the account.
- Use Android Credential Manager for Google sign-in and verify Google ID tokens on the backend with `google-auth`. Matching email never links an existing account automatically.
- Encrypt Android JWTs with AES-GCM using an Android Keystore key and namespace account data by immutable backend user ID.
- The limited S-04 Foundation contains only the custom user, normalized unique email, manager, Django password hashing, verification state, `AUTH_USER_MODEL` and migration readiness. JWT, Google, SMTP and Android work follow later.
- Read-only inspection found Django built-in migrations already applied in the shared PostgreSQL database. Custom-user migration work is blocked until the owner approves a safe development-database reset/rebuild or another reviewed recovery procedure.

## Rationale

Shared session policy reduces inconsistent treatment of protected actions, while authorization at module boundaries prevents bypassing protections through non-UI paths. The split accommodates public browsing and ADR-003's protected local-first reads.

## Consequences

- **Positive:** consistent security context, clear public/protected separation, coordinated local-data clearing.
- **Negative:** shared boundary and data owners must cooperate; deletion spans multiple responsibilities.
- **Risk:** buggy cache isolation may expose information after logout; partial deletion or falsely claimed remote deletion creates privacy issues.
- **Revisit when:** remote retention/deletion policy or new authenticated feature requirements are approved.

## Verification

Test guest browsing and denial of favourite/report writes without authentication; test protected paths bypassing ordinary UI; test signed-in offline reads, logout denial and reauthentication, cross-account isolation, and completed account deletion clearing each required local category/token. Verify report submission success/failure feedback remains truthful. Do not claim completion of unapproved remote deletion.

## AI-agent instruction derived from this ADR

> Keep browsing public and implement the approved Phase 01-C security defaults inside Account & Security. Preserve manual authenticated Google linking, the no-email-auto-link rule and account isolation. Used refresh-token blacklisting rejects reuse but is not token-family compromise detection. Use the existing SMTP boundary and test email backend. Block cached account data after logout and clear required local data on completed deletion. Do not begin the custom-user migration until the shared-database migration gate is resolved.

## Approval record

- **Abdullah:** confirmed keeping guest browsing under the current PRD and proceeded with Option B as recorded in the Role 02 discussion.
- **Broader team:** approved, as reported by Abdullah on 8 November 2026. **Accepted** applies to the described logical decision and stated conditions only; unresolved implementation details remain unapproved.
- **Project owner, Phase 01-B (26 November 2026):** approved the custom Django user model, JWT API authentication, required email verification, manual authenticated Google linking for existing users, prohibition on email-match auto-linking, and verified-Google creation for new users without identity/account collision.
- **Project owner, Phase 01-B email operations (26 November 2026):** approved an existing SMTP account with environment-held credentials, console/in-memory automated-test email and no paid transactional provider initially.
- **Project owner, Phase 01-C (26 November 2026):** approved the S-04 security defaults, limited S-04 Foundation before S-02, and deferral of logout-all-devices.
