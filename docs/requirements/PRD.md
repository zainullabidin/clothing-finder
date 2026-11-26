# Clothing Finder for Pakistan — Updated PRD for Deliverable 3

**Course:** Introduction to Software Engineering
**Deliverable:** Deliverable 3 — Architectural Context for AI-Assisted Development (requirements input)
**Document status:** Revised PRD based on the Deliverable 2 human-reviewed baseline (25 October 2026) and three additional TA-client requirements supplied 7 November 2026. The revised PRD still requires explicit TA validation.
**Baseline:** Deliverable 1 — Problem Discovery Report
**Source baseline date:** 25 October 2026
**TA requirement addendum received:** 7 November 2026 (three requirement statements supplied by the team)
**Validation status:** The Deliverable 2 baseline underwent the 16-finding Grok critique and coordinating human review on 25 October 2026. FR-17–FR-19 reproduce the three new TA-client requirements supplied for Deliverable 3. The TA has not yet been shown approving this complete revised PRD in the available record; additional member sign-offs, client approvals for earlier provisional features, and implementation tests are not claimed.
**Traceability review note:** Original FR-01–FR-16, MF-01–MF-10, EC-01–EC-40 and OQ-01–OQ-20 retain their identifiers. New TA additions use FR-17–FR-19, MF-11–MF-13, EC-41–EC-46 and OQ-21–OQ-24; the 25 October Grok review remains a separate historical record. On 8 November 2026, the team coordinator clarified post-logout access: account-associated cached favourites and previously loaded results are inaccessible after logout until the user signs in again. This clarification is not represented as separate TA approval.

> **Historical validation boundary:** At the time of this Deliverable 3 baseline, the original Deliverable 2 requirements were human-reviewed after Grok’s critique and explicit approval of the *updated full document* was still pending. No provider selection, implementation or verified test conformance was claimed at that time. Later Phase 01-A owner decisions are recorded immediately below and do not rewrite that historical evidence state.

> **Phase 01-A owner-approved implementation direction (26 Nov 2026):** PostgreSQL is the approved server database. S-01 includes AI-assisted summarization while FR-02 clarification retains its client-evidence condition. S-02 uses Serper.dev for discovery with `gl=pk`, optional city-level targeting, and Python processing of discovered retailer URLs to extract only available product facts and image references. S-03 treats a missing `last_successful_source_check_at` as requiring a refresh attempt. S-04 includes email/password registration/login, Google OAuth 2.0/OpenID Connect sign-in, email password recovery, guest browsing, backend authorization, safe account linking and account isolation. These later implementation decisions resolve only the named items; all unrelated open questions remain open.

> **Phase 01-B owner-approved authentication decisions:** S-04 uses a custom Django user model and JWT API authentication. Email verification is required. Existing users may link Google only manually from authenticated Account Settings; matching email addresses never automatically link existing accounts. New users may create accounts through verified Google sign-in when the identity is not already linked and no existing-account collision exists. At Phase 01-B, token and email details still required recommendations; the Phase 01-C decision below supersedes that open implementation state.

> **Phase 01-B owner-approved operating decisions:** S-04 initially sends real verification/recovery email through an existing SMTP account with credentials held in environment variables; automated tests use console/in-memory email and no paid transactional provider is introduced. S-02 uses only Serper's free allowance, keeps credentials server-side, reports usage/remaining allowance where available and never incurs paid usage without explicit owner approval. Codex must propose a small representative Pakistani retailer sample with discovery evidence, access status, extraction feasibility and limitations; human approval is required before live extraction, and access restrictions must never be bypassed.

> **Phase 01-C owner-approved implementation defaults (26 Nov 2026):** A limited S-04 custom-user foundation precedes S-02, followed by remaining S-04, S-01, S-03 and Phase 01 integration. SAPPHIRE, Outfitters and Khaadi are approved validation candidates, subject to separate approval before live extraction. The Phase 01-C S-02 retrieval/security limits and S-04 JWT, verification, recovery, Google, Android storage and account-isolation defaults are approved. Logout-all-devices is deferred. These decisions do not change the 16 slices, four batches, member allocations, accepted ADRs or evidence requirements.

## 0. Deliverable 2 demo — additional TA-client requirements

The following three feature requests were supplied as additional requirements for the Deliverable 3 PRD update. Their substance is retained in **FR-17–FR-19**, and their testable implications are incorporated into acceptance criteria, main flows, edge cases and traceability. Details not specified in the requests remain open for TA/team decisions.

| TA request | Added requirement | Summary |
|---|---|---|
| Req#1 | FR-17 | Side-by-side comparison of up to three clothing items with required information and explicit missing-data markers. |
| Req#2 | FR-18 | Editable personal size preferences for tops, bottoms and one-piece clothing, shown alongside retailer-provided sizes. |
| Req#3 | FR-19 | Purchased/Not Purchased checklist for the current outfit, purchased count and status changes without modifying the outfit. |

**Source and approval boundary:** The team provided the three TA-client requirement statements on 7 November 2026. The precise additional requirements are included below. Their appearance here does not claim that the TAs have already signed off on this revised PRD, nor does it settle new implementation/privacy decisions.

## 1. Product overview and problem

### 1.1 Problem statement

Muhammad Ibrahim needs a convenient way to find style-relevant clothing available in Pakistan and revisit his choices while shopping, so he can build his own outfits and access where to buy them online or in a physical store.

Deliverable 1 establishes the selected concept as a mobile clothing finder focused on Pakistan. Users discover clothing, choose the items they want to combine, and access available purchase links or store locations. The product must preserve user control and exclude shoes and accessories.

### 1.2 User need

Help clothing shoppers in Pakistan discover clothing relevant to their style, create their own outfit combinations, revisit saved choices, and find available purchasing routes.

### 1.3 User-level goal

Find suitable clothing and purchase locations, revisit saved choices, and make informed outfit decisions while shopping.

**Review note:** The consolidated source records a possible gap between the approved user-level goal and the explicit outcome of creating personal outfits. This draft preserves the recorded goal and does not silently revise the team's approved wording.

### 1.4 Product intent

Provide a mobile clothing-discovery and outfit-creation experience focused on Pakistan, allowing users to search for style-relevant clothing, compare up to three clothing items, maintain preferred clothing sizes, manually build and customize outfits, track which items in the current outfit have been purchased, optionally request complete outfit suggestions, save and revisit choices, and access available purchase links or store locations.

### 1.5 Product goals

- Discover clothing relevant to user-provided style, occasion, and budget inputs where applicable.
- Provide AI-assisted summarization within S-01 subject to an approved input/output, provider and privacy design; AI-assisted clarification retains its separate client-evidence condition.
- Let users manually create and customize outfits while retaining final control.
- Offer optional complete-outfit suggestions.
- Allow authenticated users to save, view, and remove favourites.
- Support offline access to saved favourites and previously loaded results while the user remains signed in; after logout, account-associated stored information is inaccessible until the user signs in again.
- Provide usable online purchase links and/or physical store locations where available.
- Communicate missing, conflicting, stale, or unverified listing information without implying certainty.
- Calculate outfit totals and budget status in PKR only when all required prices and conversions are usable.
- Compare up to three clothing items side by side with missing information explicitly identified.
- Let users maintain size preferences for tops, bottoms and one-piece items and view the relevant preference alongside retailer-provided size availability.
- Track Purchased/Not Purchased status for the items in the current outfit without changing which clothing items belong to that outfit.

### 1.6 Non-goals

The product will not:

- Include shoes or accessories.
- Guarantee real-time stock verification or complete purchases inside Clothing Finder.
- Perform new searches without internet access.
- Automatically relax user-selected search criteria or silently prioritize conflicting preferences.
- Automatically finalize outfits or override the user's item choices.
- Add price sorting, last-updated sorting, or a separate clothing-type filter unless later approved.
- Claim that it directly corrects third-party retailer listings.
- Introduce unapproved outfit sharing, saved outfit collections, or calendar-based outfit organization.
- Presume a selected extraction library, retailer permission, stock-verification provider, or currency API provider beyond the explicit Phase 01-A decisions.
- Treat the approved Serper.dev discovery and Python extraction direction as blanket permission to access every retailer; permission and feasibility remain source-specific.
- Infer guaranteed garment fit from a size preference or verify a purchase/payment based only on a checklist status. These are not part of the three TA-requested features.

## 2. Stakeholders and evidence status

| Stakeholder or source | Role in this draft | Evidence status |
|---|---|---|
| Clothing shoppers in Pakistan | Intended users | Supported by Deliverable 1 |
| Muhammad Ibrahim | Representative target user in Deliverable 1 | Baseline evidence |
| Client | Source of original problem, concept selection, and feedback | Use only identifiable recorded evidence when claiming client approval |
| Four-member student team | Requirements analysis and documented team decisions | Team decisions are not automatically client decisions |
| Retailers and external listing sources | Supply listing and purchase information | Source selection and data access remain open |
| External currency service | Intended support for price conversion | Provider and exchange-rate policy remain open |
| TAs acting as clients at the Deliverable 2 demo | Requested three additional features for Deliverable 3 | Requirement text supplied by the team on 7 November 2026; approval of the revised PRD has not been independently evidenced |

**Client-evidence gate:** AI-assisted style clarification (FR-02) and the refined optional complete-suggestion workflow (FR-07) are provisional pending identifiable client approval. Manual item-by-item outfit creation (FR-05) is supported by Deliverable 1 and remains primary. Their conditional acceptance criteria document intended behavior, not verified external approval.

## 3. Agreed ubiquitous language

| Term | Meaning in this draft |
|---|---|
| **Clothing listing** | A displayed record for an in-scope clothing item and its available details. |
| **Eligible listing** | A clothing item whose image actually loads for display and which has at least one usable purchasing route: an actionable online purchase link or an identifiable physical shop location. Precise URL-check frequency and store-validation mechanisms remain implementation decisions. |
| **Style** | The user's selected predefined style or written description used to guide discovery. |
| **Closest alternative** | An option presented when no exact match exists; it must not be represented as satisfying every selected criterion. |
| **Outfit** | A user-assembled combination of clothing items with no fixed minimum composition for manual creation. For the optional *complete suggestion* path, a minimal complete combination contains a top and a bottom, or a one-piece clothing item. Maximum items, category detection and duplicate handling remain open. |
| **Favourite** | A clothing item saved by an authenticated user for later access. |
| **Purchase route** | An actionable online link leading to an item/purchase page, and/or an identifiable physical store location. A broken or empty route does not qualify. Link-protocol/authentication policy and independent store verification remain undecided. |
| **Stock availability** | Whether a source explicitly indicates that an item is in stock or out of stock. A purchase route alone does not prove stock availability. |
| **NA** | The displayed stock status when current stock cannot be verified. |
| **Last-updated date** | Available listing-information date shown on the item details page as `DD Mon YYYY` (e.g. `25 Oct 2026`). This is not proof of stock verification; source timestamp/timezone semantics remain open. |
| **Offline access** | Access to stored favourites and previously loaded results while internet connectivity is unavailable and the user remains signed in. It does not include new searches or access to account-associated cached information after logout. |
| **Account deletion** | The account-deletion action that immediately clears local saved data, cached clothing results, favourites, and session tokens. Unlike deletion, logout ends access to account-associated cached information without itself requiring that the cached data be deleted. |
| **PKR** | Pakistani rupees, the currency used for outfit totals and budget classification. Source prices must show an explicit adjacent currency code, for example `PKR 2,500` or `USD 20`. |
| **Comparison view** | A side-by-side display of no more than three selected clothing items, with the same set of requested information fields and explicit missing-value labels. |
| **Personal clothing size profile** | User-maintained preferred size entries for tops, bottoms and one-piece clothing, distinct from retailer-reported available sizes. |
| **Shopping checklist** | Purchase-status tracking for each clothing item in the current outfit; a status of Purchased or Not Purchased does not alter the outfit composition or certify a completed external transaction. |

## 4. Functional requirements

The updated baseline contains **19 functional requirements**: original **FR-01–FR-16** (unchanged IDs) plus **FR-17–FR-19** from the TA-client addendum supplied on 7 November 2026. Historical requirement-ID mappings and original Accept/Modify/Reject evidence must not be guessed where the original record cannot be recovered.

### FR-01 — Search for clothing

The system shall let users search for clothing using a selected or written style, with occasion and budget inputs available as applicable.

**Acceptance criteria**
- AC-01.1: Given a predefined style is selected, when the user submits a search, the system uses that style.
- AC-01.2: Given a non-empty written style description, when the user submits a search, the system uses the written description as the style input.
- AC-01.3: When occasion and/or budget are provided, the system uses those inputs where applicable.
- AC-01.4: A search can proceed with style alone when occasion and budget are blank.
- AC-01.5: A new search attempted without internet is not represented as a successful fresh search.
**Verification note:** Performance is assessed under NFR-01, not as a separate functional acceptance criterion. Historical AC-01.6 is retired from the active AC list after Grok review (G-11).

### FR-02 — Clarify an ambiguous style request

**Provisional, pending client evidence (OQ-02).** If AI-assisted clarification is approved, when a style request is ambiguous, the system shall present possible interpretations and let the user choose, clarify, or continue with the closest interpretation.

**Status:** Team-specified conditional behavior only; the ACs below are provisional, not a client-validated implementation baseline.

**Acceptance criteria**
- AC-02.1: When a style request has multiple plausible interpretations, the system presents possible interpretations.
- AC-02.2: The user can select an interpretation.
- AC-02.3: The user can rewrite or clarify the original request.
- AC-02.4: The user can choose whether to continue with a closest interpretation.
- AC-02.5: The system does not treat its interpretation as the user's final decision.
**Review note:** Client approval for AI-assisted clarification is unverified (OQ-02); this is not an acceptance criterion.

**Phase 01-A scope note:** AI-assisted summarization is approved as part of S-01. Its exact inputs, outputs, provider, privacy handling and user-control acceptance criteria remain a supporting-design gate; this approval does not remove FR-02's client-evidence condition or authorize fabricated interpretations.

### FR-03 — Handle the absence of an exact match

When no exact clothing match is available, the system shall preserve the user's selected criteria, explain that no exact match exists, and show closest alternatives without implying that they satisfy every criterion. When it identifies conflicting preferences, it shall explain the conflict and let the user choose what to change, without silently prioritizing or altering criteria.

**Acceptance criteria**
- AC-03.1: If no exact match exists, the system explains that no exact match was found.
- AC-03.2: Available alternatives are labelled as closest alternatives and are not described as satisfying every criterion unless they do.
- AC-03.3: The system does not silently remove or relax selected style, occasion, or budget criteria.
- AC-03.4: If no alternatives exist, the system says no suitable results are available rather than fabricating results.
- AC-03.5: When the system identifies conflicting preferences, it names the conflict, retains the entered choices and offers the user a way to change the conflicting preference(s); it does not silently change any of them. If the user does not respond, no preference priority or change is assumed.
- AC-03.6: Outfit alternatives without an exact style match are not labelled as exact matches.

### FR-04 — Display eligible clothing listings and available details

The system shall display eligible clothing listings with available item details, including image, item name, price, and source information when available, and clearly indicate missing information where relevant.

**Acceptance criteria**
- AC-04.1: A listing without a successfully loaded, displayable image is excluded from eligible results; a broken image does not satisfy the image rule.
- AC-04.2: A listing is excluded if it lacks both an actionable online item/purchase link and an identifiable physical store location. An empty or known-broken route is not treated as usable.
- AC-04.3: Eligible listings display their image and available item name, price, source, purchase-link, and store-location information.
- AC-04.4: Missing non-mandatory details are indicated; the system does not invent values.
- AC-04.5: An available source price has an explicit currency code immediately next to the amount (for example `PKR 2,500` or `USD 20`); foreign-currency prices are not represented as PKR without conversion.
- AC-04.6: Conflicting source information is shown as conflicting rather than silently resolved using an unapproved source-priority rule.
- AC-04.7: Shoes and accessories are excluded.
- AC-04.8: If retrieval fails or yields no usable data, the system does not fabricate listings or claim successful retrieval.

### FR-05 — Manually create an outfit

The system shall let users manually create an outfit by selecting individual clothing items.

**Status:** Manual outfit creation is supported by the Deliverable 1 client baseline and is the primary team-approved path. Separate client evidence for the refined optional *suggestion* workflow remains pending.

**Acceptance criteria**
- AC-05.1: When a user adds an eligible item to a new outfit, that item appears in the outfit.
- AC-05.2: The user can add individual items without first starting from a suggested outfit.
- AC-05.3: The system does not automatically add items or finalize an outfit without user action.
- AC-05.4: Only in-scope clothing items can be added.
- AC-05.5: If an item's details become unavailable, the system does not invent details and indicates what is unavailable.
- AC-05.6: Manual outfit creation remains available as an alternative to complete-outfit suggestions.

### FR-06 — Add, remove, or replace outfit items

The system shall let users add, remove, or replace individual items in an outfit and choose whether to use suggested alternatives.

**Acceptance criteria**
- AC-06.1: Adding an eligible item adds it to the current outfit.
- AC-06.2: Removing an item removes it while retaining the other items.
- AC-06.3: Confirming a replacement substitutes the chosen item for the selected item.
- AC-06.4: Declining a suggested alternative does not replace the current item.
- AC-06.5: Changing one item does not unintentionally change other items.
- AC-06.6: If no suitable alternative exists, the system says so and leaves the outfit unchanged unless the user explicitly removes the item.
- AC-06.7: Suggestions never override the user's final choice.

### FR-07 — Optionally suggest complete outfits

**Provisional optional feature, pending refined-workflow client evidence (OQ-01).** The system shall optionally suggest a complete outfit based on the user's style and any occasion or budget inputs provided; style is required. For the suggestion to be presented as *complete*, it must contain a top and bottom, or one one-piece clothing item. This composition restriction does not apply to user-created manual combinations.

**Status:** Team-approved proposal; the acceptance criteria below are conditional until identifiable client evidence for this refined workflow is supplied.

**Acceptance criteria**
- AC-07.1: If the user requests a complete outfit suggestion without providing style, the system asks for style.
- AC-07.2: If style is provided but occasion and/or budget are omitted, suggestions may proceed using the supplied inputs.
- AC-07.3: The system does not claim an omitted occasion or budget was considered.
- AC-07.4: The user can choose manual outfit creation instead.
- AC-07.5: A suggested outfit can be customized through FR-06.
- AC-07.6: If no exact suggestion exists, FR-03 behavior applies.
- AC-07.7: A suggested outfit is not treated as the user's final decision.
- AC-07.8: A suggestion presented as a *complete outfit* contains a top and bottom, or a one-piece clothing item. Manually constructed outfits are not subject to this composition minimum.
**Open implementation:** How items are categorized, maximum/duplicate counts, and how incomplete suggestion candidates are handled are not yet specified.

### FR-08 — Provide optional colour and skin-tone guidance

The system shall provide optional, simple colour-pairing or matching advice using only the colour and/or skin-tone options selected by the user. Guidance is advisory text, not a search filter and not a requirement to change the user's chosen clothing.

**Acceptance criteria**
- AC-08.1: The user can choose whether to use colour guidance.
- AC-08.2: The user can choose whether to use skin-tone guidance.
- AC-08.3: The user can continue without selecting either type of guidance.
- AC-08.4: The system does not treat either option as mandatory.
- AC-08.5: When a user selects an available guidance option, the system displays brief colour-pairing or matching advice based on that selected option, without excluding an otherwise matching search result.
- AC-08.5a: The advice is optional and the user may ignore it without changing the selected search criteria.
- AC-08.6: The system does not silently impose an unapproved priority rule when optional guidance conflicts with other preferences.

### FR-09 — Manage clothing favourites

The system shall let authenticated users save, view, and remove clothing favourites; browsing shall remain available without login.

**Acceptance criteria**
- AC-09.1: An authenticated user can save an eligible clothing item as a favourite.
- AC-09.2: An authenticated user can view saved favourites.
- AC-09.3: An authenticated user can remove a favourite.
- AC-09.4: An unauthenticated user attempting to save or manage account-associated favourites is informed that authentication is required.
- AC-09.5: Browsing remains available without login.
- AC-09.6: A favourite remains visible when stock is unknown or the source reports that the item is out of stock, with the appropriate status shown.
- AC-09.7: Logout ends access to account-associated saved information until reauthentication; deletion of local saved data and cache follows FR-16.
- AC-09.8: A user can register and sign in with an email address and password through the approved account-access flow.
- AC-09.9: A user can sign in with Google through OAuth 2.0 / OpenID Connect when the configured Google identity flow succeeds.
- AC-09.10: A user can initiate email password recovery without the application disclosing another account's protected information.
- AC-09.11: Guest browsing remains available without registration or sign-in.
- AC-09.12: Protected operations are authorized by the responsible backend owner and are not secured solely by Android UI state.
- AC-09.13: Account linking must not merge accounts solely because unverified identifiers appear similar; linking requires an approved verification path, and data from one account is not exposed to another account.
- AC-09.14: The account system uses the approved custom Django user model and authenticates API requests using backend-issued JWT credentials after successful primary authentication.
- AC-09.15: Email verification is required; the system does not represent an unverified email address as verified.
- AC-09.16: An existing user can link Google only from Account Settings after authenticating to the existing account and successfully completing verified Google sign-in.
- AC-09.17: A matching email address never automatically links a Google identity to an existing account.
- AC-09.18: A new user may create an account through verified Google sign-in when the Google identity is not already linked and the flow does not collide with an existing account.

**Implementation gate:** Phase 01 uses 10-minute access and 7-day refresh JWTs with rotation and used-token blacklisting; rotated-token reuse is rejected but token-family compromise detection is not claimed. Logout-all-devices is deferred. Email verification expires after 24 hours, with a 60-second resend cooldown and five resends per email per hour. Password reset expires after one hour, with five requests per email and twenty per IP per hour; reset tokens are single-use, replacement revokes older unused tokens, and success revokes all outstanding reset and refresh tokens for the account. Google uses Credential Manager and backend ID-token verification; account data is isolated by immutable backend user ID. Exact SMTP and OAuth client configuration remain deployment inputs. None of these rules authorizes email-based automatic linking.

### FR-10 — Access stored information offline

The system shall let signed-in users access saved favourites and previously loaded clothing results with their stored information while offline. After logout, the user shall not be able to access account-associated favourites or previously loaded cached results until signing in again. New searches require internet.

**Acceptance criteria**
- AC-10.1: With internet disconnected, a signed-in user can open a previously saved favourite if its information is stored locally.
- AC-10.2: With internet disconnected, a signed-in user can open previously loaded results if their information is stored locally.
- AC-10.3: After logout, previously stored account-associated favourites and loaded results are inaccessible through the app, including offline, until the user signs in again. Logout alone does not require deletion of these cached records.
- AC-10.4: An attempted new search while offline explains that internet is required and is not presented as a fresh search.
- AC-10.5: A signed-in user can view stored purchase links and locations offline, but external websites and maps are not represented as successfully opened without connectivity.
- AC-10.6: The system does not fabricate information that was not stored or otherwise available.
- AC-10.7: Account deletion clears local saved data and cache as required by FR-16.
**Verification note:** Offline reliability is measured under NFR-02; historical AC-10.8 is retired from the active functional AC list after Grok review (G-11). The test profile remains open.

### FR-11 — Synchronize offline favourite removals

The system shall apply offline favourite removals locally and synchronize them automatically when connectivity returns, retaining the local change and providing a failure notice and retry option if synchronization repeatedly fails.

**Acceptance criteria**
- AC-11.1: Removing a favourite offline removes it from the local favourites view immediately.
- AC-11.2: The local removal is retained while synchronization is pending.
- AC-11.3: When connectivity returns, the system automatically attempts synchronization.
- AC-11.4: On successful synchronization, the synchronized state reflects the removal.
- AC-11.5: If synchronization repeatedly fails beyond the configured implementation threshold, the system shows a clear failure notice and manual retry option.
- AC-11.6: Selecting manual retry causes another synchronization attempt.
- AC-11.7: The system does not report server-side success while synchronization has failed.
- AC-11.8: For conflicting actions across devices, the intended rule is “most recent user action wins”; the system must not silently apply a different rule.

**Open details / implementation gate:** Retry count, backoff, failure threshold, and technical recency method remain implementation-dependent (OQ-09/OQ-10/OQ-20). Present AC-11.5 and AC-11.8 as intended behavior, not completed integration tests.

### FR-12 — Provide purchase links and/or store locations

The system shall provide an online purchase link and/or physical store location for an eligible listing when available, without representing either as proof of current stock.

**Acceptance criteria**
- AC-12.1: A usable online purchase link is shown and selectable when available.
- AC-12.2: A known physical store location is shown when available.
- AC-12.3: An image-bearing listing may be eligible with a usable online link even if no store location is available, or with a known store location even if no online link is available.
- AC-12.4: A listing with neither a usable online link nor a known store location is not displayed as eligible.
- AC-12.5: A purchase link or store location is never represented as proof of current stock.
- AC-12.6: When current stock cannot be verified, the displayed status is “NA”.
- AC-12.7: “Out of Stock” is displayed only when the source explicitly reports that status.
- AC-12.8: Offline users may view stored link/location information, but external websites/maps are not represented as successfully opened without connectivity.
- AC-12.9: An unusable route is not presented as a working purchase route and no replacement route is invented.

### FR-13 — Show the last-updated date on item details

The system shall show the last-updated date on a clothing item's details page when that date is available.

**Acceptance criteria**
- AC-13.1: If a listing has an available last-updated date, the item details page displays it in `DD Mon YYYY` format (for example `25 Oct 2026`).
- AC-13.2: If no date is available, the system does not invent or display an unsupported date.
- AC-13.3: The date appears on the item details page only; it is not required in search results.
- AC-13.4: The date is not represented as proof that stock was verified on that date.
- AC-13.5: A stored date remains viewable offline with the stored item information.
- AC-13.6: The date does not imply a guarantee of freshness or current stock.

### FR-14 — Calculate outfit totals and budget status in PKR

The system shall calculate outfit totals and budget status in PKR when every item has a usable price and currency conversion succeeds; otherwise it shall mark the outfit total incomplete/unavailable and not calculate budget status.

**Acceptance criteria**
- AC-14.1: If every item has a usable price and all required conversions succeed, the system displays the outfit total in PKR.
- AC-14.2: With a complete PKR total and a user budget, a total less than or equal to the budget is labelled within budget.
- AC-14.3: With a complete PKR total and a user budget, a total greater than the budget is labelled over budget.
- AC-14.4: If any item price is missing, the total is marked incomplete/unavailable and no budget status is calculated.
- AC-14.5: If any required currency conversion fails, the total is marked incomplete/unavailable and no budget status is calculated.
- AC-14.6: Missing prices are not treated as zero and items are not silently omitted from the total.
- AC-14.7: Each source price shows an adjacent explicit code (e.g. `PKR 2,500` or `USD 20`); the successfully converted outfit total is explicitly labelled PKR.
- AC-14.8: Amounts in different currencies are not added directly without successful conversion to PKR.
- AC-14.9: If no budget is supplied, a valid total may be shown, but the outfit is not labelled within/over budget.

**Open details / implementation gate:** Free currency API provider, rate time/date, rounding convention and fallback policy remain undecided (OQ-05). Successful-conversion logic can be tested with controlled conversion responses; real integration is not claimed.

### FR-15 — Report inaccurate clothing listings

The system shall let authenticated users report inaccurate in-scope clothing listings for review; the original retailer/source remains responsible for correcting the listing.

**Acceptance criteria**
- AC-15.1: An unauthenticated user attempting to report a listing is told authentication is required; no account-associated report is submitted.
- AC-15.2: An authenticated user can initiate a report identifying the in-scope clothing listing.
- AC-15.3: On successful submission, the system gives observable confirmation that the report was submitted.
- AC-15.4: If submission fails, the system says it was not successfully submitted and does not show a false success confirmation.
- AC-15.5: Reporting applies to in-scope clothing listings, not shoes or accessories.
- AC-15.6: The application does not claim it directly corrected third-party source data.
- AC-15.7: A report confirmation does not promise that the retailer will correct the listing or respond to the user.

**Open details / end-to-end gate:** Report destination/receiving service, review workflow, response time, categories and follow-up process remain undecided. These criteria cover truthful in-app submission/confirmation behavior only, not guaranteed processing by a retailer. Historical AC mapping after G-12 human choice: **old AC-15.8 → final AC-15.7**, with identical meaning; the former numbering gap was corrected in the final document.

### FR-16 — Delete an account

The system shall allow authenticated users to delete their accounts. Upon deletion, locally saved data, cached clothing results, favourites, and session tokens must be cleared immediately so that the deleted account's cached information is no longer accessible.

**Decision status:** Approved team decision recorded on 25 October 2026.

**Acceptance criteria**
- AC-16.1: An authenticated user can initiate account deletion from account management.
- AC-16.2: Upon completion of account deletion, local saved favourites, cached clothing results, account-associated local saved data, and session tokens are cleared immediately.
- AC-16.3: After deletion, the deleted account's cleared local cached information cannot be opened through the app.
- AC-16.4: Logging out without deleting the account blocks access to account-associated favourites and previously loaded cached results until the user signs in again; logout alone does not require their deletion.
- AC-16.5: The system does not claim remote records, backups, or third-party data have been deleted unless the approved deletion process establishes that outcome.

**Open details:** Remote deletion, backups, broader data retention, confirmation/re-authentication, and service-provider implementation remain open.

### FR-17 — Compare up to three clothing items side by side (TA Req#1)

**TA-provided requirement:** The system shall allow users to compare up to three clothing items side by side, displaying their images, names, prices, available sizes, stock statuses, and retailers, with missing information clearly marked as unavailable.

**Acceptance criteria**
- AC-17.1: A user can select and compare one, two or three eligible clothing items in a side-by-side view.
- AC-17.2: The comparison never displays more than three clothing items simultaneously; a request to add a fourth item is not silently accepted as a fourth comparison column.
- AC-17.3: For every compared item, the comparison displays fields for image, name, price, available sizes, stock status and retailer, using source-provided information where available.
- AC-17.4: Missing source-provided fields are visibly marked **Unavailable** (or an equivalently clear missing-data indicator); no value or size is invented.
- AC-17.5: A price, when available, retains the explicit source currency label required by FR-04 and FR-14.
- AC-17.6: Stock status follows existing BR-05/BR-06: a purchase route alone is not proof of stock; unknown/unverified stock shows **NA**, and **Out of Stock** is shown only when explicitly stated by the source. Missing stock information must be clear, not presented as available stock.
- AC-17.7: Comparison uses the existing listing eligibility rules in FR-04. If previously selected image/data later becomes unavailable, the view indicates unavailability instead of fabricating a substitute.

**Open details:** Comparison selection persistence, behavior when removing/replacing a compared item, and any additional account requirement are not defined by the TA request (OQ-21). No new comparison-specific performance target is inferred.

### FR-18 — Maintain a personal clothing size profile (TA Req#2)

**TA-provided requirement:** The system shall allow users to maintain a personal clothing size profile by entering their preferred sizes for tops, bottoms, and one-piece clothing, and shall display the corresponding preferred size alongside each item's available size information when provided by the retailer.

**Acceptance criteria**
- AC-18.1: The user can enter a preferred size separately for **tops**, **bottoms**, and **one-piece clothing**.
- AC-18.2: The user can view and update an existing preferred size in each of the three categories; updating one category does not silently overwrite the other two.
- AC-18.3: When the retailer provides available sizes for a clothing item, the interface displays those sizes together with the user's corresponding category preference, if one has been entered.
- AC-18.4: If a category has no entered preference, the system does not invent one; if retailer size information is absent, it is indicated as unavailable rather than assuming the preferred size is in stock.
- AC-18.5: The preferred size is labelled as a **user preference**, not as retailer-confirmed availability, guaranteed fit, or an automatically selected purchase size.
- AC-18.6: Available-size display remains retailer-sourced; the system must not silently convert between incompatible retailer size conventions without a separately approved rule.

**Open details:** Whether a size profile requires login, how it is stored and synchronized, and how to interpret differing retailer size standards/categories are not established by this request (OQ-22/OQ-23). If stored locally as account-associated personal data, FR-16 local deletion rules also apply.

### FR-19 — Maintain a shopping checklist for the current outfit (TA Req#3)

**TA-provided requirement:** The system shall allow users to maintain a shopping checklist for their current outfit by marking individual clothing items as Purchased or Not Purchased, displaying the number of purchased items, and allowing users to update each item's purchase status without changing the outfit composition.

**Acceptance criteria**
- AC-19.1: The current outfit has a shopping checklist that identifies its individual clothing items.
- AC-19.2: For each checklist item, the user can select or change its status between **Purchased** and **Not Purchased**.
- AC-19.3: The checklist displays the number of clothing items currently marked **Purchased**, and this number updates when a status changes.
- AC-19.4: Marking an item Purchased or Not Purchased does **not** add, remove, replace, reorder, or otherwise alter the clothing items in the current outfit.
- AC-19.5: Changing one item's purchase status does not silently change another item's status.
- AC-19.6: Checklist labels reflect a **user-recorded status** and do not claim verification of payment, order completion, delivery, or retailer stock.

**Open details:** The status initially assigned to newly added outfit items, preservation of status after outfit item removal/replacement, whether statuses survive sessions or work offline, and authentication/storage policy need human decisions (OQ-24). These questions do not weaken the explicit composition-preservation rule.


## 5. Non-functional requirements

### NFR-01 — Search performance

Under normal internet conditions, at least **95% of searches shall complete within 5 seconds**, including retrieval through the selected scraper/API.

**Verification:** Measure search duration under a documented test profile, including the retrieval time covered by the requirement.

**Open verification setup:** Reproducible hardware/network/source profile, sample size and how external-service delays are included. Numerical target retained; compliance not yet measured.

### NFR-02 — Offline reliability

At least **99% of attempts** in a defined repeated-test suite shall successfully open saved clothing items and previously loaded results with internet disconnected while the user remains signed in.

**Verification:** Record the number of successful and total offline-opening attempts while the user remains signed in.

**Open verification setup:** Repeated-test suite, denominator, stored-item dataset, device profile and how signed-in status is maintained during offline tests. Numerical target retained; compliance not yet measured.

### NFR-03 — Accessibility

The user interface shall target **WCAG 2.2 Level AA**. Readable high-contrast text, clear button labels, and usable touch targets support this target. Evaluate applicable screens and interactions against the actual standard during testing; no compliance is asserted before a documented accessibility review.

**Status:** Target selected; compliance has not yet been demonstrated through testing.

### NFR-04 — Data freshness

When a listing's last successful source check is **more than 24 hours old**, the system shall initiate a refresh attempt on **100% of eligible online listing-detail views**.

This target measures refresh-attempt coverage, not successful refresh, source correctness, or guaranteed current stock. If a refresh fails, the system must not imply that the information is current. The last-updated date remains on the item details page when available.

**Open verification setup:** Last-successful-source-check timestamp source/storage, refresh-attempt logging, data-source capability, retry method, and test fixtures. A missing `last_successful_source_check_at` triggers a refresh attempt on an eligible online detail view. Numerical target retained; compliance not yet measured. A refresh *attempt* is an initiated retrieval/check action; it is not a successful updated listing, and a failed attempt must not advance the successful timestamp.

**NFR addendum note:** The three TA requests introduce functionality and data concerns, but no new measurable speed, availability, or accessibility threshold. Existing NFR-01–NFR-04 remain unchanged; architectural implications of comparison rendering and size/checklist data handling should be assessed without inventing new numeric targets.

## 6. Business rules

- **BR-01 — Scope:** The initial product covers clothing discovery and outfit creation only; shoes and accessories are excluded.
- **BR-02 — Authentication:** Browsing may occur without login; login is required to save favourites, access account-associated stored favourites/results, and report inaccurate listings. Logout blocks access to that account-associated information until the user signs in again.
- **BR-03 — Image eligibility:** A listing without an image that actually loads for display is not eligible for display.
- **BR-04 — Purchase-route eligibility:** An eligible listing needs at least one actionable item/purchase link or identifiable physical store location; empty/known-broken routes do not qualify. Exact link-testing and store-verification procedures remain implementation-dependent.
- **BR-05 — Stock uncertainty:** A purchase link or store location does not guarantee that an item is currently in stock.
- **BR-06 — Stock labels:** Display “NA” when current stock cannot be verified; display “Out of Stock” only when the source explicitly reports that status.
- **BR-07 — Last-updated date:** Show an available last-updated date on the clothing-item details page only using `DD Mon YYYY`; exact source time-zone semantics remain open.
- **BR-08 — Outfit budget:** Evaluate outfit budget in PKR. If any item price is missing or conversion fails, the outfit is incomplete and no budget classification is calculated.
- **BR-09 — User control:** The user retains final control over outfit selection and item replacement; suggestions do not automatically override user choices. Optional complete suggestions use a top + bottom or a one-piece clothing item; manual outfits have no fixed composition minimum.
- **BR-10 — No exact match:** Preserve selected criteria and label alternatives as closest matches rather than claiming they satisfy every criterion.
- **BR-11 — Conflicting sources:** Show conflicting source information as conflicting; do not silently choose one source as authoritative without an agreed rule.
- **BR-12 — Listing correction:** The original retailer/source is responsible for correcting its listing; the application provides a report path rather than claiming to correct third-party source data.
- **BR-13 — Comparison limit and missing data:** A comparison displays no more than three clothing items; the requested fields must be present or clearly marked unavailable, with existing eligibility and source/stock uncertainty rules preserved.
- **BR-14 — Size-profile distinction:** Preferred top/bottom/one-piece sizes are user-entered preferences, not retailer stock or verified fit; corresponding retailer-provided sizes must be identified separately.
- **BR-15 — Checklist independence:** A Purchased/Not Purchased status is user-reported and changing it must not change current outfit composition. The purchased count is derived from the current checklist statuses.

## 7. Constraints

- **CON-01:** The initial target market is Pakistan.
- **CON-02:** Only clothing is in scope; shoes and accessories are excluded.
- **CON-03:** New clothing searches require internet; offline support is for saved favourites and previously loaded results while the user remains signed in. Logging out removes access to account-associated stored results and favourites until reauthentication.
- **CON-04:** Prices must be convertible to PKR for outfit-budget classification. The team intends to use a free currency API, but no provider has been selected.
- **CON-05:** Phase 01 uses PostgreSQL as the server database and Serper.dev as the SERP discovery provider. Serper.dev requests use `gl=pk` and may include optional city-level targeting. Python processes discovered retailer URLs to extract available product information and image references. This does not approve unrestricted extraction from every retailer, a specific extraction library, or a claim of field completeness; retailer permission and technical feasibility remain source-specific gates.
- **CON-06:** Third-party purchase pages and map services may require internet even when link/location details are stored for offline viewing.
- **CON-07:** Account deletion immediately clears local saved data/cache and session tokens; that data must no longer be accessible from the deleted account's local cache. Ordinary logout ends the session and blocks access to account-associated cached data but does not itself require account-data deletion.
- **CON-08:** Traceability must be retained; unrecovered historical IDs and unverified client approvals must not be presented as facts.

## 8. Main flows

The following flows are behavioral models, not substitutes for the detailed acceptance criteria.

### MF-01 — Search for clothing

**Trigger:** A user wants to discover clothing.
**Actors:** User; Clothing Finder.

1. The user opens clothing discovery without being required to log in.
2. The user selects a predefined style or enters a style description.
3. The user may provide occasion and budget inputs.
4. The user may optionally select colour or skin-tone guidance for advice; these choices do not filter search listings.
5. The user submits the search while online.
6. The system searches for eligible listings using style and applicable occasion/budget inputs.
7. Exact matches are presented when available.
8. If no exact match exists, the system preserves criteria, explains the absence of exact matches, and labels closest alternatives. If the system recognizes conflicting user preferences, it explains which are in conflict and offers the user the choice of what to change; no automatic preference priority is applied.
9. The user may change inputs and search again.

**Outcome:** Eligible results or clearly explained alternatives are shown without misleading claims. Conflicting-preference priority remains open under OQ-17.

### MF-02 — Clarify an ambiguous style request

**Trigger:** A style description has multiple plausible interpretations.
**Actors:** User; Clothing Finder; AI-assisted clarification behavior if approval evidence is verified.

1. The user submits a style description.
2. The system identifies ambiguity.
3. Possible interpretations are presented.
4. The user selects an interpretation, rewrites the request, or continues with a closest interpretation.
5. The system searches using the user's chosen direction.
6. If no exact match exists, MF-01's no-match behavior applies.

**Outcome:** The user controls interpretation. Client approval evidence for AI-assisted clarification remains pending.

### MF-03 — Review clothing listings and item details

**Trigger:** The user opens an eligible clothing result.
**Actors:** User; Clothing Finder; external listing source.

1. The system displays eligible listings with images and at least one usable purchasing route.
2. Available details, including item name, price, and source information, are displayed.
3. Missing non-mandatory details are indicated rather than invented.
4. The item details page shows the last-updated date when available.
5. Source currency is labelled clearly.
6. The user can select an available purchase route.

**Outcome:** The user can distinguish known information from missing or unverified information.

### MF-04 — Access online purchase or physical store location

**Trigger:** The user wants to purchase or locate an eligible item.
**Actors:** User; Clothing Finder; retailer/source; external website or map service.

1. The user opens an eligible item's details.
2. The system presents the usable purchase link and/or known store location.
3. The user selects the available route.
4. The system opens the external page or map service when connectivity and the destination permit.
5. Further activity occurs outside Clothing Finder.

**Outcome:** The user is directed to the available purchase option or location. A route does not prove current stock.

### MF-05 — Manually create and customize an outfit

**Trigger:** The user wants to combine clothing items.
**Actors:** User; Clothing Finder.

1. The user starts manual outfit creation.
2. The user selects eligible clothing items individually.
3. Selected items are added to the outfit.
4. The user can add, remove, or replace items.
5. The system preserves user control.
6. The system calculates totals and budget status only when every item has a usable price and required conversion succeeds.

**Outcome:** The user creates and modifies an outfit. Missing prices or failed conversions make the total incomplete/unavailable and prevent budget classification.

### MF-06 — Optionally request and customize a complete outfit suggestion

**Trigger:** The user chooses the optional suggestion path.
**Actors:** User; Clothing Finder.

1. The user chooses complete-outfit suggestions.
2. The user provides a style; style is required for this path.
3. The user may provide occasion and/or budget.
4. The user may optionally choose colour or skin-tone guidance.
5. If the optional suggestion feature has been client-approved, the system presents a suggestion based on applicable inputs. A suggestion called *complete* includes a top + bottom or one one-piece item; suggestions remain provisional until client evidence is recorded.
6. The user can accept it as a starting point, customize it, or decline it.
7. Budget evaluation follows MF-05.

**Outcome:** Suggestions remain optional and user-controlled. Client evidence for the refined combined workflow remains pending.

### MF-07 — Save and manage favourites

**Trigger:** A user wants to save or revisit clothing choices.
**Actors:** User; Clothing Finder.

1. The user browses without needing to log in.
2. To save, view, or remove account-associated favourites, the user authenticates.
3. The user saves or views a favourite.
4. The user may remove it.
5. Stored favourite details remain subject to offline-access rules.

**Outcome:** Signed-in users manage favourites; after logout, saved favourites are inaccessible until reauthentication, while unauthenticated users can still browse.

### MF-08 — Access stored information offline and synchronize removals

**Trigger:** A signed-in user opens stored results while offline or removes a favourite without connectivity.
**Actors:** User; Clothing Finder; synchronization service when available.

1. While signed in, the user opens saved favourites or previously loaded results.
2. The system displays stored information that is available locally and blocks access to account-associated cached information if the user has logged out.
3. A new search is not performed while offline.
4. If the user removes a favourite offline, the local view changes immediately.
5. When connectivity returns, the system attempts synchronization.
6. Persistent failure produces a clear notice and a manual retry option.
7. The system does not claim successful synchronization when it failed.

**Outcome:** Approved offline information remains available to signed-in users, and local removal is retained pending synchronization. After logout, account-associated cached information is inaccessible until reauthentication. Technical recency and retry details remain open.

### MF-09 — Log out or delete an account

**Trigger:** The user chooses to log out or delete their account.
**Actors:** Authenticated user; Clothing Finder.

1. The user chooses logout or account deletion.
2. Logout ends the authenticated session and blocks access to account-associated cached favourites and previously loaded results until the user signs in again; logout alone does not require deleting the cached records.
3. Account deletion clears local saved data, cached results, favourites, and session tokens immediately.
4. After deletion, the deleted account's cleared local cached information is no longer accessible.
5. The system does not claim that remote records, backups, or third-party data have been deleted unless the approved deletion process establishes that outcome.

**Outcome:** Logout blocks access to account-associated cached information without itself requiring deletion; account deletion clears the specified local data. Broader remote deletion and retention policy remain open.

### MF-10 — Handle inaccurate or conflicting listing information and report a listing

**Trigger:** The user notices inaccurate information, or listing data is incomplete, stale, conflicting, or unverified.
**Actors:** User; Clothing Finder; listing source/retailer; external data source.

1. The system displays available listing details without inventing missing information.
2. Conflicting sources are presented as conflicting rather than silently resolved.
3. Unverified stock is labelled “NA”.
4. “Out of Stock” is shown only when the source explicitly reports it.
5. The last-updated date appears on the item details page when available.
6. An authenticated user can report an inaccurate in-scope listing.
7. The system confirms successful report submission or clearly reports failure.
8. The original retailer/source remains responsible for correcting its listing.
9. Where the last successful source check is more than 24 hours old, an eligible online listing-detail view triggers a refresh attempt under NFR-04; attempt logging and unknown-age checks remain implementation-dependent.

**Outcome:** Uncertainty is communicated without misleading the user. Report destination, review workflow, and refresh implementation remain open.

### MF-11 — Compare clothing items side by side (TA Req#1)

**Trigger:** The user wants to compare clothing items.
**Actors:** User; Clothing Finder.

1. The user selects up to three eligible clothing items for comparison.
2. The system opens a side-by-side view with image, name, price, available sizes, stock status and retailer fields for each item.
3. Missing information is marked unavailable; stock uncertainty follows BR-05/BR-06 and prices retain currency labels.
4. The user reviews the differences; a fourth simultaneous comparison column is not permitted.

**Outcome:** Up to three items can be compared without fabricated information or implied stock guarantees. Comparison selection retention remains open.

### MF-12 — Enter or update personal clothing size preferences (TA Req#2)

**Trigger:** The user wants their clothing-size preferences available while browsing.
**Actors:** User; Clothing Finder; retailer data source for available sizes.

1. The user enters or updates preferred top, bottom and/or one-piece clothing sizes.
2. The system retains the entered values for the user-maintained profile according to the eventual approved storage policy.
3. When retailer-provided sizes are shown for an item, the corresponding entered preference is shown alongside them.
4. Unknown retailer size information remains clearly unavailable; preferred size does not imply fit or stock.

**Outcome:** The user can compare personal size preferences with actual retailer-provided size information. Authentication, retention and size-system conventions remain open.

### MF-13 — Update the current outfit's shopping checklist (TA Req#3)

**Trigger:** The user wants to track purchases for clothing in the current outfit.
**Actors:** User; Clothing Finder.

1. The user opens the checklist for the current outfit.
2. The system presents each current outfit item with its user-recorded Purchased/Not Purchased status (initial-state policy is still open).
3. The user changes an item's status as needed.
4. The system updates the purchased-item count using the checklist statuses.
5. The outfit's clothing-item composition remains unchanged by the status update.

**Outcome:** Purchase progress is tracked independently of outfit editing. Status persistence and behavior upon later outfit changes remain open.


## 9. Edge cases and expected behavior

The original EC-01–EC-40 identifiers and scenarios are preserved from the Deliverable 2 reviewed edge-case register. The new EC-41–EC-46 cover the three TA-client requirements; unapproved technical choices remain open.

| ID | Situation | Expected behavior | Related FR/flow | Status |
|---|---|---|---|---|
| EC-01 | No exact clothing match | Preserve the user's selected criteria, explain that no exact match exists, and show clearly labelled closest alternatives. Do not imply all criteria are satisfied. | FR-01, FR-03; MF-01 | Decided |
| EC-02 | No complete outfit matches the requested style | If the suggestion path returns no exact match, explain this and show closest alternatives without claiming they fully match. | FR-03, FR-07; MF-01, MF-06 | Decided |
| EC-03 | User's style description is ambiguous | Present possible interpretations and let the user choose or clarify. | FR-02; MF-02 | Behavior team-confirmed; AI/client evidence pending |
| EC-04 | None of the suggested interpretations fits | Allow the user to rewrite/clarify or continue with the closest interpretation. Preserve user choice. | FR-02; MF-02 | Behavior team-confirmed; AI/client evidence pending |
| EC-05 | User wants to create an outfit but has not selected any clothing items yet | Keep manual outfit creation as the primary path and let the user select individual clothing items; complete-outfit suggestions remain optional, and the user retains control. Do not force the user to start from a suggested outfit. | FR-05–FR-07; MF-05, MF-06 | Current team decision recorded; client evidence for the combined workflow remains pending |
| EC-06 | Listing has no image | Exclude the listing. | FR-04, FR-12; MF-03 | Decided |
| EC-07 | Listing has image but some non-image details are missing | Display available information and indicate missing details, provided the listing meets eligibility requirements. Do not invent missing values. | FR-04; MF-03 | Decided |
| EC-08 | Online purchase link is missing but a known store location exists | Listing may remain eligible; present the store-location route. | FR-04, FR-12; MF-03, MF-04 | Decided |
| EC-09 | Store location is missing but a usable online purchase link exists | Listing may remain eligible; present the online purchase route. | FR-04, FR-12; MF-03, MF-04 | Decided |
| EC-10 | Both online purchase link and store location are missing | Exclude the listing where neither an actionable link nor an identifiable shop location exists; an image alone is insufficient. | FR-04, FR-12; MF-03 | Decided by later team decision |
| EC-11 | Current stock cannot be verified | Display “NA”; do not imply stock is verified. | FR-04, FR-12; MF-03, MF-04, MF-10 | Label decided; verification method open |
| EC-12 | A saved item becomes unavailable or stock is unknown | Keep the favourite visible and show the appropriate status, including “NA” if stock cannot be verified or “Out of Stock” only if explicitly reported by the source. | FR-09, FR-12; MF-07 | Decided |
| EC-13 | Two sources provide conflicting listing information | Show the conflict; do not silently select one source as authoritative. | FR-04, FR-12, FR-15; MF-03, MF-10 | Decided |
| EC-14 | Last-updated date is available | Display the date on the clothing-item details page as `DD Mon YYYY`. If unavailable, do not invent a date. | FR-13; MF-03, MF-10 | Placement decided |
| EC-15 | Listing contains inaccurate information | An authenticated user can report the listing; the original source/retailer remains responsible for correction. | FR-15; MF-10 | Feature decided; report destination/review workflow open |
| EC-16 | User tries a new search without internet | Explain that a new search requires internet; allow access to previously loaded results only while signed in. | FR-01, FR-10; MF-01, MF-08 | Decided |
| EC-17 | User opens favourites offline | Display cached favourites and stored information while signed in; if logged out, require reauthentication before accessing account-associated cached favourites. | FR-09, FR-10; MF-07, MF-08 | Revised logout rule; 99% test profile open |
| EC-18 | User opens previously loaded results offline | Display previously loaded results and stored information while signed in; account-associated cached results are inaccessible after logout until reauthentication. | FR-10; MF-08 | Revised logout rule; 99% test profile open |
| EC-19 | User selects external purchase link or map while offline | While signed in, stored link/location details may be viewed, but the external website/map service may require internet. After logout, account-associated cached details are inaccessible until reauthentication. | FR-10, FR-12; MF-04, MF-08 | Revised logout rule |
| EC-20 | User browses without an account | Allow browsing. Require authentication for saving favourites and reporting inaccurate listings. | FR-09, FR-15; MF-01, MF-07, MF-10 | Decided |
| EC-21 | Account is deleted | On completed account deletion, immediately clear local saved data, favourites, cached results, and session tokens; deleted-account cached data cannot be reopened. Follow approved FR-16. Broader remote retention remains open. | FR-16; MF-09 | Decided; broader retention policy open |
| EC-22 | Broader personal-data retention/deletion question arises | Do not infer retention or deletion guarantees beyond the recorded immediate local cache/session-token clearing and saved-favourite behavior. Keep broader policy open. | FR-09, FR-10; MF-09 | Open — OQ-06 |
| EC-23 | User removes a favourite while offline | Apply removal locally immediately and queue/sync it when connectivity returns. | FR-09, FR-11; MF-08 | Decided |
| EC-24 | Synchronization fails temporarily | Keep the local change and retry automatically after connectivity returns. | FR-11; MF-08 | Decided |
| EC-25 | Synchronization continues to fail | Retain local change, show a clear failure notice, and provide a manual retry option. | FR-11; MF-08 | User-visible behavior decided; retry threshold/backoff open |
| EC-26 | Same favourite is changed on multiple devices | Apply the intended rule: the most recent user action wins. | FR-11; MF-08 | Rule decided; technical recency method open |
| EC-27 | Updates arrive out of order or devices were offline | Do not invent a conflict-resolution mechanism in the requirements. The most-recent-action rule applies, but technical determination of recency remains an implementation decision. | FR-11; MF-08 | Open — OQ-10 |
| EC-28 | Style, occasion, and budget cannot all be satisfied | Name the identified conflict, preserve entered preferences and let the user choose which to change; do not silently prioritize or modify them. | FR-01, FR-03, FR-05–FR-07; MF-01, MF-05, MF-06 | Open — OQ-17 |
| EC-29 | Optional colour/skin-tone guidance conflicts with other inputs | Offer short optional matching advice and keep discovery results unchanged; allow the user to ignore the guidance. | FR-08; MF-01, MF-06 | Open — OQ-16/OQ-17 detail |
| EC-30 | One or more outfit items has no usable price | Mark outfit total incomplete/unavailable; do not calculate budget status. | FR-14; MF-05, MF-06 | Decided |
| EC-31 | Outfit items have mixed currencies or currency conversion fails | Convert usable prices to PKR using a currency API. If any required price is missing or conversion fails, mark total incomplete/unavailable and do not calculate budget status. Provider/rate policy remains open. | FR-14; MF-05, MF-06 | Behavior decided; provider/rate policy open |
| EC-32 | AI interpretation or suggestion does not represent the user's intent | Let the user clarify/rewrite or choose whether to use the suggestion; do not make final clothing/outfit decisions on the user's behalf. AI clarification approval evidence remains pending. | FR-02, FR-06, FR-07; MF-02, MF-06 | User-control behavior decided; client evidence pending for AI clarification |
| EC-33 | Listing data is stale, unknown, or not verifiable | Do not imply data is current. Show “NA” for unverified stock and the last-updated date on item details when available. For an eligible online listing-detail view with a last successful source check older than 24 hours, initiate a refresh attempt under NFR-04; do not claim the refresh succeeded if it did not. | FR-04, FR-12, FR-13; MF-03, MF-04, MF-10 | NFR-04 24-hour/100% refresh-attempt rule approved; implementation details open |
| EC-34 | Search takes longer than the target | NFR-01 target is at least 95% of searches within 5 seconds under normal internet conditions, including scraper/API retrieval. Do not claim conformance until tested; test profile is open. | FR-01; MF-01 | Target decided; test profile open |
| EC-35 | Offline access attempt fails | For signed-in users, the system has a 99% success target for opening saved items and previously loaded results in a defined offline test suite. Actual failure handling/recovery details beyond the target are not fully specified here. | FR-10, FR-11; MF-08 | Target decided; test profile and detailed failure handling open |
| EC-36 | User cannot easily read a label or operate a control because text contrast is poor, a button label is unclear, or a touch target is difficult to use | Provide readable high-contrast text, clear button labels, and simple touch targets. WCAG 2.2 Level AA remains the target, but conformance must be evaluated rather than assumed. | NFR-03; all user-facing FRs | Expected usability behavior recorded; accessibility evaluation pending |
| EC-37 | User deletes the account while offline cached favourites/results exist | After account deletion completes, immediately clear locally saved data, favourites, cached results and session tokens. Do not treat deletion as logout; remote record retention remains open. | FR-16; MF-09 | Decided locally; server-side deletion/retention policy beyond this is not specified |
| EC-38 | User logs out while offline cached favourites/results exist | Logout ends the authenticated session and prevents access to account-associated cached favourites and previously loaded results until the user signs in again. Logout alone does not require deleting those records. | FR-10, FR-16; MF-09 | Revised logout rule |
| EC-39 | Currency conversion service fails or returns no usable conversion | Mark the outfit total incomplete/unavailable and do not calculate budget status. Do not substitute an assumed exchange rate. | FR-14; MF-05, MF-06 | Failure behavior decided; API/provider and rate policy open |
| EC-40 | Authenticated user submits an inaccurate-listing report, but report handling details are not defined | The capability to report the listing exists; do not invent report destination, review workflow, response time, or resolution guarantee. The original source remains responsible for correction. | FR-15; MF-10 | Core capability decided; handling details open |
| EC-41 | User attempts to compare a fourth clothing item | Preserve a maximum of three simultaneously compared items; do not silently add a fourth column. | FR-17; MF-11 | TA requirement; selection behavior open — OQ-21 |
| EC-42 | A compared item lacks retailer size, price, name, retailer or current stock data | Show the existing information and clearly mark missing fields unavailable; use existing stock uncertainty conventions rather than inventing availability or price. | FR-17, FR-04; MF-11 | TA requirement; data source details open |
| EC-43 | User has no preferred size for an item's clothing category | Do not fabricate a preferred size; show the retailer's available sizes if provided. | FR-18; MF-12 | TA requirement; profile storage open — OQ-22 |
| EC-44 | Retailer provides no sizes or uses an incompatible size notation | Mark absent sizes unavailable and do not claim that a user preference is an exact retailer size or fit. | FR-18; MF-12 | TA requirement; notation/mapping open — OQ-23 |
| EC-45 | User changes an outfit item's status between Purchased and Not Purchased | Update the purchased count and individual item status without changing outfit composition or other item statuses. | FR-19, FR-05, FR-06; MF-13 | TA requirement |
| EC-46 | An outfit item is subsequently added, removed or replaced after checklist statuses exist | Do not invent a reset, inheritance or persistence policy for statuses. Updating purchase status itself must never change outfit composition. | FR-19, FR-06; MF-05, MF-13 | Additional decision required — OQ-24 |

## 10. Open questions register

Open questions must remain visible until the team records a decision or evidence. A team decision that resolves one part of a question does not automatically resolve its technical or client-evidence aspects.

| ID | Status | Unresolved question or required follow-up |
|---|---|---|
| OQ-01 | Team-level conflict resolved; client evidence pending | Identify client evidence for the refined workflow combining primary manual outfit creation with optional complete-outfit suggestions and item replacement. |
| OQ-02 | Client evidence pending | Identify evidence for client approval of AI-assisted style clarification. Keep the feature provisional until then. |
| OQ-03 | Partly answered | PostgreSQL is the approved server database. Serper.dev is the approved discovery provider using `gl=pk` with optional city targeting, and Python processes discovered retailer URLs. Use is limited to the free allowance with no paid credits or automatic upgrades; credentials remain server-side. SAPPHIRE, Outfitters and Khaadi are the approved validation candidates, but separate human approval is required before live extraction. Permission, access and field/freshness capabilities remain open per source. |
| OQ-04 | Open | How will current stock be assessed and the approved “NA” / “Out of Stock” labels be applied? |
| OQ-05 | Open | Select free currency API, exchange-rate time/date, rounding and any fallback rules. Existing missing-price/conversion-failure outcomes remain fixed. |
| OQ-06 | Open | What is the broader remote deletion, backup, retention and third-party data policy, and how will access to account-associated cached data be blocked on shared devices after logout? Immediate local deletion on account deletion remains required. |
| OQ-07 | Partly answered | Post-logout access to account-associated cached favourites/results is prohibited until reauthentication. Existing users link Google manually from authenticated Account Settings, and matching emails never auto-link; verified Google sign-in may create a new account when no collision exists. Remaining linking confirmation/error behavior and the method for protecting account-associated caches on shared or multi-account devices remain undecided. |
| OQ-08 | Open | What service/recipient actually receives inaccurate-listing reports, and what are the review workflow, categories and response expectations? In-app submission/failure feedback is settled. |
| OQ-09 | Open | What synchronization retry threshold and backoff should apply? |
| OQ-10 | Open | How should synchronization conflicts be resolved technically while honoring “most recent user action wins”? |
| OQ-11 | Answered | Where should the last-updated date appear? Current decision: on the item details page only, when available. |
| OQ-12 | Open | What exact test profile and denominator will be used to verify offline behavior? |
| OQ-13 | Answered by team; compliance evaluation open | WCAG 2.2 Level AA is the selected accessibility target. Conformance has not yet been demonstrated through testing (DL-64; NFR-03). |
| OQ-14 | Search target answered; test profile open | At least 95% of searches must complete in five seconds under documented normal internet conditions, including selected scraper/API retrieval. Define the reproducible test profile (DL-62, DL-65; NFR-01). |
| OQ-15 | Answered | Preserve criteria, explain that no exact match exists, and show clearly labelled closest alternatives. |
| OQ-16 | Answered at output level; implementation design open | Guidance is optional user-selected **short text matching advice**, not search filtering or mandatory input. Visual examples are not required. |
| OQ-17 | Behavior chosen; recognition details open | If the system detects conflicting preferences, explain the conflict and let the user choose what to change; never silently relax criteria. Conflict-detection and no-response UI details remain open. |
| OQ-18 | Eligibility selected; validation method open | Listings need a successfully loading image and an actionable purchase link or identifiable store location; link-test frequency and location validation procedure remain open. |
| OQ-19 | Answered | The last-updated date appears on the item details page only, when available. |
| OQ-20 | Core behavior answered; technical details open | Persistent synchronization failure produces a notice and manual retry option; retry thresholds and backoff remain open. |
| OQ-21 | Open — TA Req#1 | Should the selected comparison set persist across screens/sessions? How does the user replace or remove a selection, and is any authentication needed? The **three-item cap** is already fixed. |
| OQ-22 | Open — TA Req#2 | Does the size profile require an account, and how are size preferences retained, isolated on shared devices, synchronized and deleted? Do not invent a storage service. |
| OQ-23 | Open — TA Req#2 | What size notation/category mapping should be supported across different retailers and for one-piece clothing? No fit inference or automatic normalization has been approved. |
| OQ-24 | Open — TA Req#3 | What initial checklist status applies to newly added outfit items? What happens to statuses on removal/replacement and across sessions/offline use? Only the Purchased/Not Purchased update, purchased count and invariant outfit composition are settled. |

### Additional implementation and verification questions

The following details must also remain open until supported by a recorded decision (including the new OQ-21–OQ-24 items above):

- How will the 24-hour last-successful-source-check condition be represented and evaluated?
- Missing `last_successful_source_check_at` triggers a refresh attempt on an eligible online detail view; the attempt must be observable and a failure must not advance the successful timestamp.
- How will a refresh attempt be recorded for NFR-04 verification?
- What reproducible search test profile will be used for NFR-01?
- What repeated-test suite and denominator will be used for NFR-02?
- How will WCAG 2.2 Level AA conformance be evaluated?
- How will historical FR, BR, and Constraint IDs be reconciled with the current stable IDs?
- Where the original Accept/Modify/Reject record cannot be recovered, how will that gap be documented without inventing an outcome?

## 10A. Human-validation decisions and verification readiness

Human decisions were recorded on 25 October 2026 after the separately supplied Grok critique. The coordinating reviewer selected suggested Option A for all sixteen simplified questions. **Those questions were authored to simplify Grok’s findings, not asked verbatim by Grok.** Full issue wording, human rationale, Accept/Modify/Reject outcomes and exact change mappings are in `PRD_Critique_and_Human_Validation_Log.md`.

### Deliverable 3 TA-client addendum (7 November 2026)

- **Req#1 → FR-17:** Up to three items compared side by side; requested fields and missing-data indicators are mandatory; stock/currency rules remain consistent with the original PRD.
- **Req#2 → FR-18:** A user-maintained preferred-size profile covers tops, bottoms and one-piece items; relevant preference displays alongside retailer-provided sizes without asserting fit or stock.
- **Req#3 → FR-19:** The current outfit has Purchased/Not Purchased status per item and a purchased count; status changes leave outfit composition intact.
- **Human-validation gate:** These are additional TA-client requirements supplied for inclusion; the revised document still needs recorded TA review/validation. No further implementation decisions are implied.

### Newly clarified product behavior

- **G-02 / OQ-17:** Identify and explain detected contradictory preferences; keep user choices unchanged and let the user decide what to edit. Do not assume how long to wait for a response.
- **G-03 / BR-03–04:** Images must successfully display; purchase links must be actionable and store locations identifiable. Detailed validation method is not yet selected.
- **G-04 / FR-05 and FR-07:** Manual combinations are unrestricted by a mandatory composition minimum. A *complete suggested outfit*, if the provisional feature is client approved, contains a top and a bottom or a one-piece clothing item. Item classification and duplicate handling remain open.
- **G-05 / FR-08:** Optional, short, user-requested colour matching text advice does not filter clothing results.
- **G-13 / FR-13:** Available last-updated dates use `DD Mon YYYY`; time-zone semantics of upstream timestamps remain unspecified.
- **G-14 / FR-04 and FR-14:** Explicit currency code is adjacent to each price, e.g. `PKR 2,500` or `USD 20`.

### Verification status (no system test is claimed)

| ID | Target | What must be set before execution | Current status |
|---|---|---|---|
| NFR-01 | ≥95% searches within 5s | Network/device profile; data source and retrieval timing; sample size; how timeouts count | Target approved; **not tested** |
| NFR-02 | ≥99% cached item/result opens succeed offline while signed in | Test device, cached fixtures, signed-in state, denominator, failure logging | Target approved; **not tested** |
| NFR-03 | WCAG 2.2 Level AA | Screen coverage, audit method and evidence from implemented UI | Target approved; **not audited** |
| NFR-04 | 100% refresh attempts on qualifying online detail views older than 24h | Check-timestamp capture, attempt logging, missing-timestamp policy, fixture source | Target approved; **not tested** |

### Acceptance criterion ID-change record

| Original draft ID | Final disposition | Why |
|---|---|---|
| AC-01.6 | Retired from active FR ACs | Merely repeated NFR-01; retained here for audit mapping. |
| AC-10.8 | Retired from active FR ACs | Merely repeated NFR-02; retained here for audit mapping. |
| AC-15.8 | Renumbered as **AC-15.7**, same intended behavior | Human-approved cleanup after G-12. |

### Continued open implementation / privacy items

Phase 01-A selected PostgreSQL, Serper.dev discovery with `gl=pk` and optional city targeting, Python processing of discovered retailer URLs, and the approved S-04 access capabilities. Phase 01-B selected a custom Django user model, JWT API authentication, required email verification, the manual Google-linking rules recorded in AC-09.14–AC-09.18, an existing SMTP account for initial email delivery, and free-allowance-only Serper usage. Phase 01-C selected the bounded S-02 retrieval defaults, SAPPHIRE/Outfitters/Khaadi validation candidates, the S-04 security defaults summarized above and the revised execution order. Per-retailer permission and live extraction remain gated; exact SMTP/OAuth configuration, report destination, unrelated privacy/retention policy and third-party deletion guarantees remain open. After logout, account-associated cached favourites/results must not be accessible until reauthentication. Phase 01 rejects reused rotated refresh tokens but does not claim token-family compromise detection.

## 11. Traceability and evidence management

Maintain traceability using:

**User Need → User Goal → Product Intent → Functional/Non-functional Requirement → Acceptance Criterion → Main Flow / Edge Case**

Current source traceability includes the Deliverable 1 baseline, decision-log references DL-01–DL-69 where recorded, original OQ-01–OQ-20, the approved additions for FR-16/NFR-04, and the three 7 November 2026 TA-client requests mapped to FR-17–FR-19 and OQ-21–OQ-24.

### Current FR to main-flow / edge-case crosswalk

| FR | Main flows | Relevant edge cases |
|---|---|---|
| FR-01 | MF-01 | EC-01, EC-03, EC-16, EC-28, EC-34 |
| FR-02 | MF-02 | EC-03, EC-04, EC-32 |
| FR-03 | MF-01, MF-02 | EC-01, EC-02, EC-28, EC-32 |
| FR-04 | MF-03, MF-10 | EC-06–EC-14, EC-33 |
| FR-05 | MF-05 | EC-05, EC-28, EC-30, EC-31 |
| FR-06 | MF-05, MF-06 | EC-05, EC-28, EC-30–EC-32 |
| FR-07 | MF-06 | EC-02, EC-05, EC-28–EC-32 |
| FR-08 | MF-06 | EC-29, EC-36 |
| FR-09 | MF-07 | EC-12, EC-17, EC-20, EC-23 |
| FR-10 | MF-08, MF-09 | EC-16–EC-19, EC-35, EC-38 |
| FR-11 | MF-08 | EC-23–EC-27 |
| FR-12 | MF-04, MF-10 | EC-08–EC-13, EC-19, EC-33 |
| FR-13 | MF-03, MF-10 | EC-14, EC-33 |
| FR-14 | MF-05, MF-06 | EC-30, EC-31, EC-39 |
| FR-15 | MF-10 | EC-15, EC-20, EC-40 |
| FR-16 | MF-09 | EC-21, EC-37, EC-38 |
| FR-17 (TA Req#1) | MF-11 | EC-41, EC-42 |
| FR-18 (TA Req#2) | MF-12 | EC-43, EC-44 |
| FR-19 (TA Req#3) | MF-13 | EC-45, EC-46 |

NFR-04 is additionally linked to MF-03/MF-10 and EC-14/EC-33. The new TA requests interact with FR-04 (comparison eligibility), FR-06 (outfit composition), BR-05–06 (stock), FR-16 (account-associated local data deletion) and NFR-03 (accessible UI). Historical ID evidence may still be incomplete; these are current working mappings, not invented original references.

Rules for maintaining the record:

1. Preserve the historical decision log. Do not backdate later team decisions into earlier conversations.
2. Do not invent client quotations, meeting evidence, approval dates, historical IDs, or Accept/Modify/Reject outcomes.
3. Use the current stable requirement IDs in this draft; mark historical ID mappings unverified until the original register is recovered.
4. Keep the latest approved wording for FR-16 and NFR-04, even where archived source snapshots contain older statuses. Preserve the three new TA statements as separate post-Deliverable-2 additions.
5. Keep client-evidence gaps separate from implementation questions.
6. Record each later human decision with its date, rationale, source, and affected requirement/flow/edge-case/acceptance-criterion IDs.
7. Maintain the Group Contribution Log separately, showing each of the four members' meaningful contributions and review decisions.

## 12. Explicitly unapproved decisions and exclusions

Except for the explicit Phase 01-A decisions recorded above, this draft does not establish:

- A specific Python extraction library, unrestricted retailer permission, guaranteed retailer field coverage, or retailer-specific extraction contract. PostgreSQL and Serper.dev discovery are approved, but source feasibility remains gated.
- A chosen stock-verification provider or a guarantee of real-time stock accuracy.
- A chosen currency API provider or exchange-rate policy.
- A guaranteed report-review service level or retailer response.
- Automatic correction of third-party listing information.
- Saved outfit collections, outfit sharing, or calendar-based organization.
- Automatic relaxation or priority ranking of conflicting search criteria.
- Additional AI functionality beyond the recorded clarification/suggestion scope.
- Remote account deletion, backup deletion, or third-party retention guarantees not established by an approved process.
- Automatic size recommendation/fit guarantees, retailer-size normalization, purchase/payment verification, or an automatic checklist-driven change to outfit composition.
- A specific authentication, storage, synchronization or retention architecture for the new comparison, size-profile and checklist features.
- Token-family compromise detection/family-wide revocation, exact SMTP and Google OAuth client configuration, remaining manual-link error presentation, or isolation guarantees beyond the approved Phase 01-C mechanisms.

## 13. Updated PRD validation status and remaining evidence

**Status: REVISED DELIVERABLE 3 REQUIREMENTS BASELINE. The Deliverable 2 portion is human-reviewed; FR-17–FR-19 reflect TA-client requests. Explicit TA validation of this revised PRD is pending.**

This document preserves the coordinating reviewer’s Deliverable 2 decisions across all 16 Grok findings (G-01–G-16) and integrates three additional TA-client requirements supplied on 7 November 2026. It does not conceal unresolved matters or claim implementation/testing. The original `Draft_PRD.md` and `PRD_Critique_and_Human_Validation_Log.md` remain separate historical artifacts. Before architectural decisions are finalized under Deliverable 3, the team should obtain recorded TA validation of this updated PRD.

### Still required before treating this as the TA-validated architectural input

1. **Client-evidence integrity:** Obtain actual client records for provisional AI style clarification and the refined optional complete-outfit suggestion. Manual creation is supported by Deliverable 1 and is not held hostage to the optional features.
2. **Historical candidate decisions:** Recover the original Role 03 Accept/Modify/Reject review of AI-generated requirements where available; unrecovered historical mappings remain clearly unverified and are not retroactively invented.
3. **Test evidence:** NFR compliance and end-to-end provider behavior cannot be claimed before implementation and documented test execution.
4. **Group participation:** Insert each member’s actual shared-project chat/branch link and individual review evidence in the Process Evidence document. The single coordinating reviewer’s choices do not by themselves prove separate sign-off by all four members.
5. **TA validation of revised PRD:** Review FR-17–FR-19, their acceptance criteria and OQ-21–OQ-24 with the TAs and record any confirmations/changes before the Deliverable 3 architectural context is locked. Preserve the original Deliverable 2 submission and critique log separately.

**Recording TA requirements does not, by itself, prove TA validation of every added interpretation or settle the open questions.**
