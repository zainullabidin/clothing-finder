# Clothing Finder — Retailer Candidate Shortlist & Validation Results

**Status:** Validation complete; awaiting human approval for live extraction  
**Last validated:** 2026-11-29  
**Discovery provider:** Serper.dev (`gl=pk`, optional city targeting)

---

> [!IMPORTANT]
> No extraction from any source listed here is authorized until a human reviewer completes the approval gate for that source. Setting `extraction_enabled=True` without that approval violates ADR-002 and AGENTS.md §7.

---

## Validation Summary Matrix

| Retailer | Domain | `robots.txt` | Access / ToS | Extraction Feasibility | Image Accessibility | Recommendation |
|---|---|---|---|---|---|---|
| **Khaadi** | `pk.khaadi.com` | HTTP 200; allows `/kurta/...` product pages; disallows `/account`, `/cart`, `/checkout`, `/women/`, `/buy/`, `/*source=` | ToS (`terms-condition-pk.html`) governs personal retail use by Weaves Corporation Limited; no explicit `robots.txt` block on product detail pages | **High** — full `schema.org/Product` JSON-LD extracted cleanly (`name`, `description`, `price_amount`, `currency`, `stock_status`, `image_url`, `purchase_url`) and passed `normalize_product()` | **Accessible** — `pk.khaadi.com/on/demandware.static/.../*.jpg` returned `HTTP 200 image/jpeg` | **Recommend for human approval** (subject to ToS/IP sign-off & stripping `?source=` query params) |
| **SAPPHIRE** | `pk.sapphireonline.pk` | HTTP 200; allows `/collections/*/products/*.html`; blocks `/search`, `/account`, `/cart`, `/checkout`, `MJ12bot`, `BLEXBot`, etc. | Personal non-commercial retail use (`pages/privacy-policy.html`, `pages/exchanges-return.html`) | **Low (Incompatible)** — no `Product` JSON-LD, no `og:image`, no `product:price` meta; lazy-loaded base64 placeholder `<img>`; `normalize_product()` returned `None` | **Not accessible in raw HTML** — images are `data:image/png;base64,...` placeholders requiring JS hydration | **Do not approve** without a custom SFCC/HTML extractor |
| **Outfitters** | `outfitters.com.pk` | HTTP 200; Shopify storefront; requires agents to identify and use UCP/MCP (`/.well-known/ucp`, `/api/ucp/mcp`) without scripted workarounds | ToS (`pages/terms-conditions`) asserts IP/copyright; Shopify terms apply; active rate-limiting (`HTTP 429`) on direct HTTP requests | **Blocked** — `HTTP 429 Too Many Requests` returned on `/collections/women`, `/collections/women.json`, and `/products/f0155-309` | **Blocked** — product page inaccessible due to `HTTP 429` | **Do not approve** (anti-bot/rate-limit block + UCP/MCP requirement) |

---

## Detailed Validation Evidence

### 1. Khaadi (`pk.khaadi.com`)
- **DB Status:** `CANDIDATE`, `extraction_enabled=False`
- **`robots.txt` (`https://pk.khaadi.com/robots.txt`):** HTTP 200. Disallows `/account`, `/cart`, `/checkout`, `/orderconfirm`, `/wishlist`, `/on/demandware.store/`, `/c/*_*`, `/women/`, `/buy/`, `/search?q=*`, and query parameters such as `/*source=`, `/*prefn`, `/*pmin=`. Sitemap at `https://pk.khaadi.com/sitemap_index.xml`.
- **ToS (`https://pk.khaadi.com/terms-condition-pk.html`):** HTTP 200. Governs use of the online store by Weaves Corporation Limited for browsing and purchasing clothing/accessories.
- **Tested Product Pages:**
  1. `https://pk.khaadi.com/kurta/1-26-412-A-A1-VG_MULTI.html` (HTTP 200)
     - Extracted via `json_ld`: `name="Kurta"`, `description="Dyed | Viscose Twill"`, `price_amount="6000.00"`, `currency="PKR"`, `stock_status="IN_STOCK"`, `purchase_url="https://pk.khaadi.com/kurta/1-26-412-A-A1-VG_MULTI.html"`, `image_url="https://pk.khaadi.com/on/demandware.static/-/Sites-khaadi-master-catalog/default/dw6cd95bd6/images/hi-res/1-26-412-a-a1_multi_1.jpg"`
     - `normalize_product()`: **Passed** (`NormalizedProduct` created)
     - Image `HEAD`: `HTTP 200 image/jpeg`
  2. `https://pk.khaadi.com/kurta/1-26-412-A-B1-VG_MULTI.html` (HTTP 200)
     - Extracted via `json_ld`: `name="Kurta"`, `price_amount="5500.00"`, `currency="PKR"`, `stock_status="IN_STOCK"`
     - `normalize_product()`: **Passed**
     - Image `HEAD`: `HTTP 200 image/jpeg`
- **Approval Blockers:** Human ToS/IP sign-off required; note that Serper URLs containing `?source=` must be normalized/stripped to canonical URLs to respect `Disallow: /*source=`.

### 2. SAPPHIRE (`pk.sapphireonline.pk`)
- **DB Status:** `CANDIDATE`, `extraction_enabled=False`
- **`robots.txt` (`https://pk.sapphireonline.pk/robots.txt`):** HTTP 200. Allows product/collection pages for `User-agent: *`; disallows `/search`, `/account`, `/cart`, `/checkout`, `*demandware.store*`, and specific crawler user-agents (`MJ12bot`, `BLEXBot`, etc.). Sitemap at `https://pk.sapphireonline.pk/sitemap_1.xml` and `sitemap_0-product.xml` (4,409 product URLs).
- **Tested Product Pages:**
  1. `https://pk.sapphireonline.pk/collections/unstitched-shop-by-category-sale/products/0000USGDADD8.html` (HTTP 200, 335 KB)
  2. `https://pk.sapphireonline.pk/collections/unstitched-shop-by-category-sale/products/0002472FUS4B.html` (HTTP 200, 334 KB)
- **Extractor / Normalizer Compatibility:**
  - `extract_product()` extracted only `name` and `description` via `<meta>` tags.
  - No `schema.org/Product` JSON-LD present (only `Organization`, `ClothingStore`, `WebPage`).
  - No `og:image`, `product:price:amount`, or `product:price:currency` meta tags.
  - Images in raw HTML are `data:image/png;base64,...` lazy-load placeholders.
  - `normalize_product()` returned `None` (missing `image_url` and `purchase_url`).
- **Approval Blockers:** Incompatible with existing `extractor.py` / `normalizer.py` without custom HTML/JS extraction; ToS/IP sign-off.

### 3. Outfitters (`outfitters.com.pk`)
- **DB Status:** `CANDIDATE`, `extraction_enabled=False`
- **`robots.txt` (`https://outfitters.com.pk/robots.txt`):** HTTP 200. Shopify storefront (`https://www.shopify.com/legal/terms`). Explicitly instructs automated agents to identify themselves and use supported UCP/MCP interfaces (`/.well-known/ucp`, `/api/ucp/mcp`) without scripted workarounds.
- **ToS (`https://outfitters.com.pk/pages/terms-conditions`):** HTTP 200. Asserts all intellectual property rights (text, graphics, software, design) under Pakistani copyright law and international conventions.
- **Tested Endpoints:**
  - `https://outfitters.com.pk/collections/women` -> `HTTP 429 Too Many Requests`
  - `https://outfitters.com.pk/collections/women.json?limit=5` -> `HTTP 429 Too Many Requests`
  - `https://outfitters.com.pk/products/f0155-309` -> `HTTP 429 Too Many Requests`
- **Approval Blockers:** Blocked by `HTTP 429` rate-limiting/anti-bot control; `robots.txt` mandates UCP/MCP rather than HTML scraping; ToS IP restrictions.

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

## How to Activate a Source After Human Approval

```bash
# Example: approve Khaadi after human sign-off
cd /Users/osamao/Desktop/clothing-finder/backend
source .venv/bin/activate
python manage.py shell -c "
from apps.catalog.models import RetailerSource
src = RetailerSource.objects.get(domain='pk.khaadi.com')
src.access_status = 'APPROVED'
src.extraction_enabled = True
src.save()
print('Updated:', src.name, src.access_status, src.extraction_enabled)
"
```

Restart the backend server after updating. No migration required.
