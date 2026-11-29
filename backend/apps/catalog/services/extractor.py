import json
from dataclasses import dataclass
from urllib.parse import urljoin

from bs4 import BeautifulSoup


@dataclass(frozen=True)
class ExtractedFact:
    value: object
    method: str


def _product_json_ld(soup):
    for script in soup.find_all("script", attrs={"type": "application/ld+json"}):
        try:
            data = json.loads(script.string or script.get_text())
        except (TypeError, json.JSONDecodeError):
            continue
        candidates = data if isinstance(data, list) else [data]
        expanded = []
        for candidate in candidates:
            if isinstance(candidate, dict) and isinstance(candidate.get("@graph"), list):
                expanded.extend(candidate["@graph"])
            else:
                expanded.append(candidate)
        for candidate in expanded:
            if not isinstance(candidate, dict):
                continue
            kinds = candidate.get("@type", [])
            kinds = [kinds] if isinstance(kinds, str) else kinds
            if "Product" in kinds:
                return candidate
    return {}


def _meta(soup, *names):
    for name in names:
        tag = soup.find("meta", attrs={"property": name}) or soup.find(
            "meta", attrs={"name": name}
        )
        if tag and tag.get("content"):
            return tag["content"].strip()
    return None


def extract_product(html, page_url):
    soup = BeautifulSoup(html, "html.parser")
    product = _product_json_ld(soup)
    facts = {}

    def put(key, value, method):
        if value not in (None, "", []):
            facts.setdefault(key, ExtractedFact(value, method))

    if product:
        image = product.get("image")
        if isinstance(image, list):
            image = image[0] if image else None
        elif isinstance(image, dict):
            image = image.get("url")
        offers = product.get("offers") or {}
        if isinstance(offers, list):
            offers = offers[0] if offers else {}
        put("name", product.get("name"), "json_ld")
        put("description", product.get("description"), "json_ld")
        put("category", product.get("category"), "json_ld")
        put("image_url", urljoin(page_url, image) if image else None, "json_ld")
        put("purchase_url", urljoin(page_url, offers.get("url") or page_url), "json_ld")
        put("price_amount", offers.get("price"), "json_ld")
        put("currency", offers.get("priceCurrency"), "json_ld")
        availability = str(offers.get("availability") or "").lower()
        if "outofstock" in availability:
            put("stock_status", "OUT_OF_STOCK", "json_ld")
        elif "instock" in availability:
            put("stock_status", "IN_STOCK", "json_ld")
        put("retailer_updated_at", product.get("dateModified"), "json_ld")

    put("name", _meta(soup, "og:title", "twitter:title"), "metadata")
    put("description", _meta(soup, "og:description", "description"), "metadata")
    image = _meta(soup, "og:image", "twitter:image")
    put("image_url", urljoin(page_url, image) if image else None, "metadata")
    put("price_amount", _meta(soup, "product:price:amount"), "metadata")
    put("currency", _meta(soup, "product:price:currency"), "metadata")

    heading = soup.find("h1")
    put("name", heading.get_text(" ", strip=True) if heading else None, "semantic_html")
    buy_link = soup.find("a", href=True, string=lambda value: value and "buy" in value.lower())
    if buy_link:
        put("purchase_url", urljoin(page_url, buy_link["href"]), "semantic_html")
    return facts
