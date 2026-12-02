from django.db import transaction
from django.utils import timezone
from django.utils.dateparse import parse_datetime

from apps.catalog.models import (
    Listing,
    ListingFact,
    PurchaseRoute,
    RetailerSource,
    SourceCheckAttempt,
)

from .extractor import extract_product
from .normalizer import normalize_product


@transaction.atomic
def persist_extracted_listing(*, source, page_url, html, record_attempt=True):
    if (
        source.access_status != RetailerSource.AccessStatus.APPROVED
        or not source.extraction_enabled
    ):
        raise PermissionError("Retailer extraction is not approved.")

    extracted = extract_product(html, page_url)
    normalized = normalize_product(extracted)
    if normalized is None:
        return None

    updated_value = extracted.get("retailer_updated_at")
    retailer_updated_at = parse_datetime(str(updated_value.value)) if updated_value else None
    checked_at = timezone.now()
    listing, _ = Listing.objects.update_or_create(
        source=source,
        canonical_url=page_url,
        defaults={
            "name": normalized.name,
            "description": getattr(extracted.get("description"), "value", None),
            "image_url": normalized.image_url,
            "price_amount": normalized.price_amount,
            "currency": normalized.currency,
            "stock_status": normalized.stock_status,
            "retailer_updated_at": retailer_updated_at,
            "last_successful_source_check_at": checked_at,
            "has_conflicts": normalized.has_conflicts,
        },
    )
    listing.purchase_routes.all().delete()
    if normalized.purchase_url:
        PurchaseRoute.objects.create(
            listing=listing,
            kind=PurchaseRoute.Kind.ONLINE,
            url=normalized.purchase_url,
            label=f"Buy from {source.name}",
            source_url=page_url,
        )
    if normalized.store_location:
        PurchaseRoute.objects.create(
            listing=listing,
            kind=PurchaseRoute.Kind.STORE,
            location_text=normalized.store_location,
            label=f"Visit {source.name}",
            source_url=page_url,
        )

    listing.facts.all().delete()
    for field_name, fact in extracted.items():
        ListingFact.objects.create(
            listing=listing,
            field_name=field_name,
            value=fact.value,
            source_url=page_url,
            extraction_method=fact.method,
            is_conflicting=False,
        )
    if record_attempt:
        SourceCheckAttempt.objects.create(
            source=source,
            listing=listing,
            started_at=checked_at,
            completed_at=checked_at,
            outcome=SourceCheckAttempt.Outcome.SUCCEEDED,
        )
    return listing
