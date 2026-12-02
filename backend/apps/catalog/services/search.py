from dataclasses import dataclass
from decimal import Decimal

from django.conf import settings

from apps.catalog.models import Listing, PurchaseRoute
from apps.catalog.serializers import ListingSerializer
from apps.catalog.services.live_discovery import FIXTURE_SOURCE_DOMAIN
from apps.catalog.services.normalizer import EXCLUDED_TERMS


@dataclass(frozen=True)
class CatalogListingRecord:
    id: str
    name: str | None
    description: str | None
    price_amount: Decimal | None
    currency: str | None
    stock_status: str
    stock_display: str
    source_name: str
    source_domain: str
    has_conflicts: bool
    store_locations: list[str]
    has_online_route: bool
    fact_texts: list[str]
    serialized: dict


def _is_in_clothing_scope(listing: Listing, fact_texts: list[str]) -> bool:
    scope_text = " ".join(
        part for part in [listing.name or "", *fact_texts] if part
    ).lower().replace("/", " ").replace("-", " ")
    words = set(scope_text.split())
    return not bool(words & EXCLUDED_TERMS)


def get_eligible_listing_candidates(*, include_fixtures: bool | None = None) -> list[CatalogListingRecord]:
    """Centralized Listings & Retrieval read interface for Search & Discovery."""
    allow_fixtures = (
        getattr(settings, "DEMO_FIXTURES_ENABLED", False)
        if include_fixtures is None
        else include_fixtures
    )
    queryset = (
        Listing.objects.select_related("source")
        .prefetch_related("purchase_routes", "facts")
        .exclude(image_url="")
        .filter(purchase_routes__is_usable=True)
        .distinct()
    )
    if not allow_fixtures:
        queryset = queryset.exclude(source__domain=FIXTURE_SOURCE_DOMAIN)

    records: list[CatalogListingRecord] = []
    stock_labels = dict(Listing.StockStatus.choices)

    for listing in queryset:
        usable_routes = [route for route in listing.purchase_routes.all() if route.is_usable]
        if not listing.image_url or not usable_routes:
            continue

        fact_texts = [
            f"{fact.field_name} {fact.value}"
            for fact in listing.facts.all()
            if fact.value not in (None, "", [])
        ]
        if not _is_in_clothing_scope(listing, fact_texts):
            continue

        store_locations = [
            route.location_text
            for route in usable_routes
            if route.kind == PurchaseRoute.Kind.STORE and route.location_text
        ]
        has_online_route = any(
            route.kind == PurchaseRoute.Kind.ONLINE and route.url
            for route in usable_routes
        )
        serialized = ListingSerializer(listing).data
        records.append(
            CatalogListingRecord(
                id=str(listing.id),
                name=listing.name,
                description=listing.description,
                price_amount=listing.price_amount,
                currency=listing.currency,
                stock_status=listing.stock_status,
                stock_display=stock_labels.get(listing.stock_status, "NA"),
                source_name=listing.source.name,
                source_domain=listing.source.domain,
                has_conflicts=listing.has_conflicts,
                store_locations=store_locations,
                has_online_route=has_online_route,
                fact_texts=fact_texts,
                serialized=serialized,
            )
        )
    return records
