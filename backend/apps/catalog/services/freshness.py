"""S-03 Listing Freshness — view-triggered refresh orchestration.

Owned by: Listings & Retrieval (catalog).
Trigger: ListingViewSet.retrieve (detail-view request).
Contract:
  - A listing is eligible for refresh if it has at least one usable ONLINE
    purchase route AND its source is APPROVED + extraction_enabled AND
    last_successful_source_check_at is NULL or older than 24 hours.
  - Concurrent refreshes for the same listing are deduplicated (at most one
    in-flight refresh per listing).
  - Refresh runs in a daemon thread so the detail-view response is not blocked.
  - A failed refresh (including NormalizationRejected) NEVER advances
    last_successful_source_check_at.
  - Exactly one SourceCheckAttempt represents each refresh operation
    (STARTED → SUCCEEDED/FAILED).
  - Abandoned STARTED attempts older than STALE_STARTED_TIMEOUT are closed as
    FAILED (AbandonedAttempt) without introducing new infrastructure.
"""

import logging
import threading
from datetime import timedelta

from django.db import connections
from django.utils import timezone

from apps.catalog.models import Listing, PurchaseRoute, RetailerSource, SourceCheckAttempt
from apps.catalog.services.fetcher import SafeFetcher
from apps.catalog.services.retrieval import persist_extracted_listing

logger = logging.getLogger(__name__)

FRESHNESS_THRESHOLD = timedelta(hours=24)
STALE_STARTED_TIMEOUT = timedelta(seconds=30)

_in_flight_lock = threading.Lock()
_in_flight_listings: set[str] = set()


def needs_refresh(listing) -> bool:
    """Return True if the listing qualifies for a view-triggered source refresh.

    Eligibility requires ALL of:
    1. At least one usable ONLINE purchase route exists.
    2. The listing's source is APPROVED and extraction_enabled=True.
    3. last_successful_source_check_at is None OR older than 24 hours.
    """
    has_online_route = listing.purchase_routes.filter(
        kind=PurchaseRoute.Kind.ONLINE,
        is_usable=True,
    ).exists()
    if not has_online_route:
        return False

    source = listing.source
    if (
        source.access_status != RetailerSource.AccessStatus.APPROVED
        or not source.extraction_enabled
    ):
        return False

    checked_at = listing.last_successful_source_check_at
    if checked_at is None:
        return True
    return timezone.now() - checked_at > FRESHNESS_THRESHOLD


def expire_abandoned_attempts(listing=None) -> int:
    """Mark abandoned STARTED attempts older than STALE_STARTED_TIMEOUT as FAILED."""
    cutoff = timezone.now() - STALE_STARTED_TIMEOUT
    qs = SourceCheckAttempt.objects.filter(
        outcome=SourceCheckAttempt.Outcome.STARTED,
        started_at__lt=cutoff,
    )
    if listing is not None:
        qs = qs.filter(listing=listing)

    with _in_flight_lock:
        active_ids = set(_in_flight_listings)

    closed = 0
    now = timezone.now()
    for attempt in qs:
        if attempt.listing_id and str(attempt.listing_id) in active_ids:
            continue
        attempt.outcome = SourceCheckAttempt.Outcome.FAILED
        attempt.failure_category = "AbandonedAttempt"
        attempt.completed_at = now
        attempt.save(update_fields=["outcome", "failure_category", "completed_at"])
        closed += 1
    return closed


def _perform_refresh(listing_id: str) -> None:
    """Execute the actual refresh for a listing by ID (runs in daemon thread)."""
    try:
        try:
            listing = (
                Listing.objects.select_related("source")
                .prefetch_related("purchase_routes")
                .get(pk=listing_id)
            )
        except Listing.DoesNotExist:
            logger.warning("S-03 refresh: listing %s not found", listing_id)
            return

        expire_abandoned_attempts(listing)

        if not needs_refresh(listing):
            # Another thread already refreshed it concurrently; nothing to do.
            return

        source = listing.source
        online_route = listing.purchase_routes.filter(
            kind=PurchaseRoute.Kind.ONLINE,
            is_usable=True,
        ).first()
        if online_route is None:
            return

        started_at = timezone.now()
        attempt = SourceCheckAttempt.objects.create(
            source=source,
            listing=listing,
            started_at=started_at,
            outcome=SourceCheckAttempt.Outcome.STARTED,
        )

        fetcher = SafeFetcher()
        try:
            result = fetcher.fetch(
                online_route.url,
                allowed_hosts={source.domain},
                access_approved=(
                    source.access_status == RetailerSource.AccessStatus.APPROVED
                    and source.extraction_enabled
                ),
                worker_mode=False,
            )
            updated_listing = persist_extracted_listing(
                source=source,
                page_url=result.url,
                html=result.text,
                record_attempt=False,
            )
            attempt.http_status = result.status_code
            if updated_listing is None:
                attempt.outcome = SourceCheckAttempt.Outcome.FAILED
                attempt.failure_category = "NormalizationRejected"
            else:
                attempt.outcome = SourceCheckAttempt.Outcome.SUCCEEDED
        except Exception as exc:  # noqa: BLE001
            logger.warning("S-03 refresh failed for listing %s: %s", listing_id, exc)
            attempt.outcome = SourceCheckAttempt.Outcome.FAILED
            attempt.failure_category = type(exc).__name__
            # last_successful_source_check_at is NOT advanced on failure —
            # persist_extracted_listing returned None, was not called, or raised.
        finally:
            attempt.completed_at = timezone.now()
            attempt.save()
    finally:
        with _in_flight_lock:
            _in_flight_listings.discard(listing_id)


def _perform_refresh_thread(listing_id: str) -> None:
    """Thread entrypoint: runs _perform_refresh and closes thread-local DB connections."""
    try:
        _perform_refresh(listing_id)
    finally:
        connections.close_all()


def attempt_refresh_async(listing) -> bool:
    """Spawn a daemon thread to refresh the listing if not already in flight.

    Returns True if a refresh thread was started, False if deduplicated.
    """
    listing_id = str(listing.pk)
    expire_abandoned_attempts(listing)

    with _in_flight_lock:
        if listing_id in _in_flight_listings:
            return False
        has_active_db_attempt = SourceCheckAttempt.objects.filter(
            listing=listing,
            outcome=SourceCheckAttempt.Outcome.STARTED,
        ).exists()
        if has_active_db_attempt:
            return False
        _in_flight_listings.add(listing_id)

    thread = threading.Thread(
        target=_perform_refresh_thread,
        args=(listing_id,),
        daemon=True,
        name=f"s03-refresh-{listing_id[:8]}",
    )
    try:
        thread.start()
    except Exception:
        with _in_flight_lock:
            _in_flight_listings.discard(listing_id)
        raise
    return True
