"""Clothing comparison service (FR-17 / S-13).

Provides guest-accessible side-by-side comparison of up to 3 eligible clothing
items, reusing Listings & Retrieval rules and marking missing fields
explicitly as Unavailable without fabricating data.
"""

from __future__ import annotations

import uuid

from apps.catalog.models import Listing, RetailerSource
from apps.catalog.serializers import ListingSerializer
from apps.catalog.services.search import _is_in_clothing_scope

MAX_COMPARISON_ITEMS = 3
UNAVAILABLE_LABEL = "Unavailable"


def _extract_available_sizes(listing: Listing) -> list[str]:
    sizes: list[str] = []
    seen: set[str] = set()
    for fact in listing.facts.all():
        if fact.field_name.strip().lower() not in ("size", "sizes", "available_sizes"):
            continue
        raw = fact.value
        candidates = raw if isinstance(raw, list) else [raw]
        for entry in candidates:
            if entry in (None, ""):
                continue
            text = str(entry).strip()
            if text and text not in seen:
                seen.add(text)
                sizes.append(text)
    return sizes


def _is_listing_eligible(listing: Listing) -> bool:
    if (
        listing.source.access_status != RetailerSource.AccessStatus.APPROVED
        or not listing.source.extraction_enabled
    ):
        return False
    if not listing.image_url:
        return False
    if not listing.purchase_routes.filter(is_usable=True).exists():
        return False
    fact_texts = [
        f"{fact.field_name} {fact.value}"
        for fact in listing.facts.all()
        if fact.value not in (None, "", [])
    ]
    return _is_in_clothing_scope(listing, fact_texts)


def _serialize_comparison_item(listing: Listing) -> dict:
    base = ListingSerializer(listing).data
    sizes = _extract_available_sizes(listing)
    price = base["price"]
    price_display = (
        f"{price['currency']} {price['amount']}" if price else UNAVAILABLE_LABEL
    )
    name_display = listing.name.strip() if listing.name and listing.name.strip() else UNAVAILABLE_LABEL
    retailer_name = (
        listing.source.name.strip()
        if listing.source and listing.source.name and listing.source.name.strip()
        else UNAVAILABLE_LABEL
    )
    sizes_display = ", ".join(sizes) if sizes else UNAVAILABLE_LABEL

    missing_fields: list[str] = []
    if name_display == UNAVAILABLE_LABEL:
        missing_fields.append("name")
    if not listing.image_url:
        missing_fields.append("image")
    if price is None:
        missing_fields.append("price")
    if not sizes:
        missing_fields.append("available_sizes")
    if retailer_name == UNAVAILABLE_LABEL:
        missing_fields.append("retailer")

    return {
        "id": str(listing.id),
        "is_available": True,
        "unavailable_reason": None,
        "image_url": listing.image_url or None,
        "name": listing.name,
        "name_display": name_display,
        "price": price,
        "price_display": price_display,
        "available_sizes": sizes,
        "available_sizes_display": sizes_display,
        "stock": base["stock"],
        "retailer": retailer_name,
        "source": base["source"],
        "purchase_routes": base["purchase_routes"],
        "has_conflicts": base["has_conflicts"],
        "missing_fields": missing_fields,
    }


def _unavailable_comparison_item(listing_id: uuid.UUID) -> dict:
    return {
        "id": str(listing_id),
        "is_available": False,
        "unavailable_reason": "Listing is currently unavailable or no longer eligible for comparison.",
        "image_url": None,
        "name": None,
        "name_display": UNAVAILABLE_LABEL,
        "price": None,
        "price_display": UNAVAILABLE_LABEL,
        "available_sizes": [],
        "available_sizes_display": UNAVAILABLE_LABEL,
        "stock": {"status": Listing.StockStatus.UNKNOWN, "display": "NA"},
        "retailer": UNAVAILABLE_LABEL,
        "source": None,
        "purchase_routes": [],
        "has_conflicts": False,
        "missing_fields": ["image", "name", "price", "available_sizes", "retailer"],
    }


def build_comparison_payload(listing_ids: list[uuid.UUID]) -> dict:
    deduped_ids: list[uuid.UUID] = []
    seen: set[uuid.UUID] = set()
    for item_id in listing_ids:
        if item_id not in seen:
            seen.add(item_id)
            deduped_ids.append(item_id)

    listings_by_id = {
        listing.id: listing
        for listing in Listing.objects.select_related("source")
        .prefetch_related("purchase_routes", "facts")
        .filter(id__in=deduped_ids)
    }

    items: list[dict] = []
    for item_id in deduped_ids:
        listing = listings_by_id.get(item_id)
        if listing is None or not _is_listing_eligible(listing):
            items.append(_unavailable_comparison_item(item_id))
        else:
            items.append(_serialize_comparison_item(listing))

    return {
        "max_items": MAX_COMPARISON_ITEMS,
        "count": len(items),
        "items": items,
    }
