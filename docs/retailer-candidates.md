# Clothing Finder — Retailer Candidate Shortlist

**Status:** Awaiting human approval for live extraction  
**Last reviewed:** 2026-11-29  
**Discovery provider:** Serper.dev (`gl=pk`, optional city targeting)

---

> [!IMPORTANT]
> No extraction from any source listed here is authorized until a human reviewer completes the approval gate for that source. Setting `extraction_enabled=True` without that approval violates ADR-002 and AGENTS.md §7.

---

## Approval Process (required for each source)

Before setting `extraction_enabled=True` on any `RetailerSource` row:

1. Confirm the retailer's Terms of Service permit automated access
2. Confirm `robots.txt` does not disallow the fetch paths
3. Conduct a manual test fetch and verify product data is accessible, non-paywalled and structurally parseable
4. Review extracted fields: title, price, currency, images, stock, purchase URL
5. Confirm images are hosted on the retailer's own domain (not a third-party CDN requiring separate permission)
6. Record findings and present to the project owner for sign-off
7. After sign-off: set `access_status = APPROVED` and `extraction_enabled = True` on the DB row

---

## Candidate 1 — SAPPHIRE

| Field | Value |
|-------|-------|
| Name | SAPPHIRE |
| Domain | `pk.sapphireonline.pk` |
| DB `access_status` | `CANDIDATE` |
| DB `extraction_enabled` | `False` |
| Country targeting | `gl=pk` ✓ |
| Category | Women's and men's Pakistani fashion |

**Known access restrictions / limitations:**
- Heavy use of JavaScript rendering; product listing pages may require JS execution to populate product cards
- BeautifulSoup4 (plain HTTP) may not see full product data without rendering
- Must confirm whether JSON-LD or Open Graph metadata is present in the raw HTML `<head>` for price/title extraction
- Must verify `robots.txt` at `pk.sapphireonline.pk/robots.txt`

**Serper discovery evidence:**  
Not yet tested live. Must be validated via a sandboxed Serper query (`q="sapphire women kurta site:pk.sapphireonline.pk"`, `gl=pk`, `num=10`) before this field can be populated.

**Approval status:** ❌ Not approved — awaiting ToS review, robots.txt check and extraction feasibility test

---

## Candidate 2 — Outfitters

| Field | Value |
|-------|-------|
| Name | Outfitters |
| Domain | `outfitters.com.pk` |
| DB `access_status` | `CANDIDATE` |
| DB `extraction_enabled` | `False` |
| Country targeting | `gl=pk` ✓ |
| Category | Women's and men's casual / western-influenced Pakistani fashion |

**Known access restrictions / limitations:**
- Product pages typically server-rendered; JSON-LD or meta tags may be present
- Must confirm price and stock fields are present in raw HTML
- Must verify `robots.txt` at `outfitters.com.pk/robots.txt`
- Some product pages redirect to login for certain categories — must verify guest access

**Serper discovery evidence:**  
Not yet tested live.

**Approval status:** ❌ Not approved — awaiting ToS review, robots.txt check and extraction feasibility test

---

## Candidate 3 — Khaadi

| Field | Value |
|-------|-------|
| Name | Khaadi |
| Domain | `pk.khaadi.com` / `khaadi.com` |
| DB `access_status` | `CANDIDATE` |
| DB `extraction_enabled` | `False` |
| Country targeting | `gl=pk` ✓ |
| Category | Women's and men's Pakistani ethnic fashion |

**Known access restrictions / limitations:**
- Uses Shopify-based infrastructure — structured product JSON often embedded in page source (`application/json` script tags)
- Shopify pages typically include JSON-LD product schema; extraction may be straightforward
- Must verify `robots.txt` at `pk.khaadi.com/robots.txt`
- Confirm canonical domain (`pk.khaadi.com` vs `khaadi.com`); redirect behaviour must be validated under the 3-redirect SSRF policy

**Serper discovery evidence:**  
Not yet tested live. Shopify infrastructure suggests higher extraction feasibility than JS-heavy SPAs.

**Approval status:** ❌ Not approved — awaiting ToS review, robots.txt check and extraction feasibility test

---

## Internal Fixture Source (reference only)

| Field | Value |
|-------|-------|
| Name | Clothing Finder Fixtures |
| Domain | `fixture.clothingfinder.invalid` |
| DB `access_status` | `APPROVED` |
| DB `extraction_enabled` | `True` |
| Purpose | Seeded demo data for development; never sent to Serper |

Fixture listings are excluded from all live API responses unless `DEMO_FIXTURES_ENABLED=True`.

---

## How to Activate a Source After Approval

```bash
# Example: approve SAPPHIRE after human sign-off
cd /Users/osamao/Desktop/clothing-finder/backend
source .venv/bin/activate
python manage.py shell -c "
from apps.catalog.models import RetailerSource
src = RetailerSource.objects.get(domain='pk.sapphireonline.pk')
src.access_status = 'APPROVED'
src.extraction_enabled = True
src.save()
print('Updated:', src.name, src.access_status, src.extraction_enabled)
"
```

Restart the backend server after updating. No migration required.
