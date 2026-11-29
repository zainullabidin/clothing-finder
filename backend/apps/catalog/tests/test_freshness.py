"""S-03 Freshness — TDD test suite.

Tests:
  1. needs_refresh returns True when last_successful_source_check_at is None.
  2. needs_refresh returns True when last check > 24 h ago.
  3. needs_refresh returns False when last check <= 24 h ago (fresh).
  4. needs_refresh returns False when no usable ONLINE route exists.
  5. needs_refresh returns False when source is CANDIDATE (not APPROVED).
  6. needs_refresh returns False when source is APPROVED but extraction_enabled=False.
  7. _perform_refresh on success: SourceCheckAttempt is SUCCEEDED and
     last_successful_source_check_at is advanced.
  8. _perform_refresh on failure: SourceCheckAttempt is FAILED and
     last_successful_source_check_at is NOT advanced.
  9. SourceCheckAttempt starts as STARTED before fetcher returns.
 10. Detail API response includes source_check field with
     last_successful_source_check_at.
 11. attempt_refresh_async spawns a daemon thread (smoke-test).
"""

from datetime import timedelta
from pathlib import Path
from unittest.mock import MagicMock, patch
import threading

from django.test import TestCase, TransactionTestCase
from django.urls import reverse
from django.utils import timezone
from rest_framework.test import APIClient, APITestCase

from apps.catalog.models import Listing, PurchaseRoute, RetailerSource, SourceCheckAttempt
from apps.catalog.services.freshness import (
    FRESHNESS_THRESHOLD,
    _perform_refresh,
    attempt_refresh_async,
    needs_refresh,
)

FIXTURES = Path(__file__).parent / "fixtures"


# ---------------------------------------------------------------------------
# Helpers
# ---------------------------------------------------------------------------

def _make_source(domain="test.example.pk", approved=True, extraction_enabled=True):
    return RetailerSource.objects.create(
        name="Test Source",
        domain=domain,
        access_status=(
            RetailerSource.AccessStatus.APPROVED
            if approved
            else RetailerSource.AccessStatus.CANDIDATE
        ),
        extraction_enabled=extraction_enabled,
    )


def _make_listing(source, last_checked=None, with_online_route=True):
    listing = Listing.objects.create(
        source=source,
        canonical_url=f"https://{source.domain}/products/item-1",
        name="Test Listing",
        image_url=f"https://{source.domain}/img/item-1.jpg",
        last_successful_source_check_at=last_checked,
    )
    if with_online_route:
        PurchaseRoute.objects.create(
            listing=listing,
            kind=PurchaseRoute.Kind.ONLINE,
            url=listing.canonical_url,
            label="Buy",
            is_usable=True,
        )
    return listing


# ---------------------------------------------------------------------------
# needs_refresh unit tests
# ---------------------------------------------------------------------------

class NeedsRefreshTests(TestCase):

    def test_null_check_at_is_eligible(self):
        """Listing with no prior check is always eligible."""
        source = _make_source()
        listing = _make_listing(source, last_checked=None)
        self.assertTrue(needs_refresh(listing))

    def test_stale_check_is_eligible(self):
        """Listing last checked >24 h ago is eligible."""
        source = _make_source()
        stale = timezone.now() - FRESHNESS_THRESHOLD - timedelta(seconds=1)
        listing = _make_listing(source, last_checked=stale)
        self.assertTrue(needs_refresh(listing))

    def test_fresh_check_is_not_eligible(self):
        """Listing last checked within 24 h is NOT eligible."""
        source = _make_source()
        fresh = timezone.now() - timedelta(hours=1)
        listing = _make_listing(source, last_checked=fresh)
        self.assertFalse(needs_refresh(listing))

    def test_no_usable_online_route_is_not_eligible(self):
        """Without a usable ONLINE route, listing is never eligible."""
        source = _make_source()
        listing = _make_listing(source, last_checked=None, with_online_route=False)
        # Add only a STORE route.
        PurchaseRoute.objects.create(
            listing=listing,
            kind=PurchaseRoute.Kind.STORE,
            location_text="Lahore",
            is_usable=True,
        )
        self.assertFalse(needs_refresh(listing))

    def test_unusable_online_route_is_not_eligible(self):
        """An is_usable=False ONLINE route does not qualify the listing."""
        source = _make_source()
        listing = _make_listing(source, last_checked=None, with_online_route=False)
        PurchaseRoute.objects.create(
            listing=listing,
            kind=PurchaseRoute.Kind.ONLINE,
            url=listing.canonical_url,
            is_usable=False,
        )
        self.assertFalse(needs_refresh(listing))

    def test_candidate_source_is_not_eligible(self):
        """Source with CANDIDATE access_status blocks eligibility."""
        source = _make_source(approved=False)
        listing = _make_listing(source, last_checked=None)
        self.assertFalse(needs_refresh(listing))

    def test_approved_but_extraction_disabled_is_not_eligible(self):
        """APPROVED source with extraction_enabled=False blocks eligibility."""
        source = _make_source(extraction_enabled=False)
        listing = _make_listing(source, last_checked=None)
        self.assertFalse(needs_refresh(listing))


# ---------------------------------------------------------------------------
# _perform_refresh tests (synchronous, with mocked fetcher)
# ---------------------------------------------------------------------------

class PerformRefreshTests(TestCase):
    """Test the internal _perform_refresh function synchronously."""

    def _html(self):
        return (FIXTURES / "product_jsonld.html").read_text()

    def test_success_records_succeeded_attempt_and_advances_check_at(self):
        """Successful refresh: SourceCheckAttempt=SUCCEEDED, last_successful_source_check_at advances."""
        source = _make_source()
        listing = _make_listing(source, last_checked=None)
        before = timezone.now()

        mock_result = MagicMock()
        mock_result.url = listing.canonical_url
        mock_result.text = self._html()
        mock_result.status_code = 200

        with patch("apps.catalog.services.freshness.SafeFetcher") as MockFetcher:
            MockFetcher.return_value.fetch.return_value = mock_result
            _perform_refresh(str(listing.pk))

        listing.refresh_from_db()
        self.assertIsNotNone(listing.last_successful_source_check_at)
        self.assertGreaterEqual(listing.last_successful_source_check_at, before)

        attempt = SourceCheckAttempt.objects.filter(listing=listing).latest("started_at")
        self.assertEqual(attempt.outcome, SourceCheckAttempt.Outcome.SUCCEEDED)
        self.assertIsNotNone(attempt.completed_at)
        self.assertEqual(SourceCheckAttempt.objects.filter(listing=listing).count(), 1)

    def test_normalization_rejection_records_failed_attempt_and_preserves_timestamp(self):
        """If persist_extracted_listing() returns None, record FAILED, never SUCCEEDED."""
        source = _make_source()
        listing = _make_listing(source, last_checked=None)

        mock_result = MagicMock()
        mock_result.url = listing.canonical_url
        mock_result.text = "<html><head><title>Leather Shoes</title></head><body><h1>Leather Shoes</h1></body></html>"
        mock_result.status_code = 200

        with patch("apps.catalog.services.freshness.SafeFetcher") as MockFetcher:
            MockFetcher.return_value.fetch.return_value = mock_result
            _perform_refresh(str(listing.pk))

        listing.refresh_from_db()
        self.assertIsNone(listing.last_successful_source_check_at)
        attempts = SourceCheckAttempt.objects.filter(listing=listing)
        self.assertEqual(attempts.count(), 1)
        attempt = attempts.get()
        self.assertEqual(attempt.outcome, SourceCheckAttempt.Outcome.FAILED)
        self.assertEqual(attempt.failure_category, "NormalizationRejected")
        self.assertIsNotNone(attempt.completed_at)

    def test_failure_records_failed_attempt_and_does_not_advance_check_at(self):
        """Failed refresh: SourceCheckAttempt=FAILED, last_successful_source_check_at unchanged."""
        source = _make_source()
        listing = _make_listing(source, last_checked=None)

        with patch("apps.catalog.services.freshness.SafeFetcher") as MockFetcher:
            MockFetcher.return_value.fetch.side_effect = RuntimeError("Network error")
            _perform_refresh(str(listing.pk))

        listing.refresh_from_db()
        self.assertIsNone(listing.last_successful_source_check_at)

        attempt = SourceCheckAttempt.objects.filter(listing=listing).latest("started_at")
        self.assertEqual(attempt.outcome, SourceCheckAttempt.Outcome.FAILED)
        self.assertEqual(attempt.failure_category, "RuntimeError")
        self.assertIsNotNone(attempt.completed_at)

    def test_attempt_is_created_as_started_before_fetch(self):
        """SourceCheckAttempt record is created with STARTED outcome at the beginning.

        The SourceCheckAttempt is created with outcome=STARTED before the fetch is
        attempted. We verify this by reading the initial outcome from the DB (via pk)
        after _perform_refresh completes — the first attempt's outcome at the moment
        of its INSERT was STARTED (even though it is later updated to FAILED by save()).
        """
        source = _make_source()
        listing = _make_listing(source, last_checked=None)
        created_pks = []

        original_create = SourceCheckAttempt.objects.create

        def capturing_create(**kwargs):
            # Capture the initial outcome keyword passed to create().
            created_pks.append(kwargs.get("outcome", SourceCheckAttempt.Outcome.STARTED))
            return original_create(**kwargs)

        with patch("apps.catalog.services.freshness.SafeFetcher") as MockFetcher:
            MockFetcher.return_value.fetch.side_effect = RuntimeError("fail fast")
            with patch.object(SourceCheckAttempt.objects, "create", side_effect=capturing_create):
                _perform_refresh(str(listing.pk))

        # The outcome kwarg passed to create() must have been STARTED.
        self.assertEqual(len(created_pks), 1)
        self.assertEqual(created_pks[0], SourceCheckAttempt.Outcome.STARTED)

    def test_nonexistent_listing_is_handled_gracefully(self):
        """_perform_refresh with a nonexistent UUID should not raise."""
        import uuid
        _perform_refresh(str(uuid.uuid4()))  # Must not raise.

    def test_fresh_listing_is_skipped_by_perform_refresh(self):
        """If the listing becomes fresh between the trigger and thread execution, skip."""
        source = _make_source()
        fresh = timezone.now() - timedelta(hours=1)
        listing = _make_listing(source, last_checked=fresh)

        # No fetcher calls expected because needs_refresh returns False.
        with patch("apps.catalog.services.freshness.SafeFetcher") as MockFetcher:
            _perform_refresh(str(listing.pk))
            MockFetcher.assert_not_called()


# ---------------------------------------------------------------------------
# attempt_refresh_async smoke test
# ---------------------------------------------------------------------------

class AttemptRefreshAsyncTests(TestCase):

    def test_spawns_daemon_thread_without_blocking(self):
        """attempt_refresh_async should return immediately after spawning a thread."""
        source = _make_source(domain="async.example.pk")
        listing = _make_listing(source, last_checked=None)

        spawned = []

        def capturing_start(self_thread):
            spawned.append(self_thread)
            # Don't actually start the thread to keep the test fast and DB-safe.

        with patch.object(threading.Thread, "start", capturing_start):
            attempt_refresh_async(listing)

        self.assertEqual(len(spawned), 1)
        self.assertTrue(spawned[0].daemon)

    def test_concurrent_refresh_attempts_are_deduplicated(self):
        """Only one in-flight refresh thread should be spawned per listing."""
        source = _make_source(domain="dedup.example.pk")
        listing = _make_listing(source, last_checked=None)

        spawned = []

        def capturing_start(self_thread):
            spawned.append(self_thread)

        with patch.object(threading.Thread, "start", capturing_start):
            first = attempt_refresh_async(listing)
            second = attempt_refresh_async(listing)

        self.assertTrue(first)
        self.assertFalse(second)
        self.assertEqual(len(spawned), 1)

    def test_abandoned_started_attempt_is_marked_failed_and_allows_refresh(self):
        """Stale STARTED attempt (> timeout) is closed as FAILED/AbandonedAttempt."""
        source = _make_source(domain="abandoned.example.pk")
        listing = _make_listing(source, last_checked=None)
        stale_started = SourceCheckAttempt.objects.create(
            source=source,
            listing=listing,
            started_at=timezone.now() - timedelta(seconds=60),
            outcome=SourceCheckAttempt.Outcome.STARTED,
        )

        mock_result = MagicMock()
        mock_result.url = listing.canonical_url
        mock_result.text = (FIXTURES / "product_jsonld.html").read_text()
        mock_result.status_code = 200

        with patch("apps.catalog.services.freshness.SafeFetcher") as MockFetcher:
            MockFetcher.return_value.fetch.return_value = mock_result
            _perform_refresh(str(listing.pk))

        stale_started.refresh_from_db()
        self.assertEqual(stale_started.outcome, SourceCheckAttempt.Outcome.FAILED)
        self.assertEqual(stale_started.failure_category, "AbandonedAttempt")
        self.assertIsNotNone(stale_started.completed_at)
        self.assertEqual(
            SourceCheckAttempt.objects.filter(
                listing=listing,
                outcome=SourceCheckAttempt.Outcome.SUCCEEDED,
            ).count(),
            1,
        )


# ---------------------------------------------------------------------------
# Detail API — source_check field contract
# ---------------------------------------------------------------------------

class DetailApiSourceCheckTests(APITestCase):

    def setUp(self):
        self.source = RetailerSource.objects.create(
            name="Check Source",
            domain="api-check.example.pk",
            access_status=RetailerSource.AccessStatus.APPROVED,
            extraction_enabled=True,
        )
        self.listing = Listing.objects.create(
            source=self.source,
            canonical_url="https://api-check.example.pk/products/shirt",
            name="Shirt",
            image_url="https://api-check.example.pk/img/shirt.jpg",
        )

    def test_source_check_null_when_never_checked(self):
        """Detail response includes source_check with null last_successful_source_check_at."""
        # Suppress background thread for predictable test.
        with patch("apps.catalog.views.attempt_refresh_async"):
            response = self.client.get(
                reverse("catalog:listing-detail", kwargs={"pk": self.listing.pk})
            )
        self.assertEqual(response.status_code, 200)
        self.assertIn("source_check", response.data)
        self.assertIsNone(response.data["source_check"]["last_successful_source_check_at"])

    def test_source_check_includes_iso_timestamp_when_checked(self):
        """Detail response source_check reflects last_successful_source_check_at as ISO."""
        checked = timezone.now()
        self.listing.last_successful_source_check_at = checked
        self.listing.save()

        with patch("apps.catalog.views.attempt_refresh_async"):
            response = self.client.get(
                reverse("catalog:listing-detail", kwargs={"pk": self.listing.pk})
            )
        self.assertEqual(response.status_code, 200)
        sc = response.data["source_check"]
        self.assertIsNotNone(sc["last_successful_source_check_at"])
        # Value should be parseable as ISO 8601.
        from django.utils.dateparse import parse_datetime
        self.assertIsNotNone(parse_datetime(sc["last_successful_source_check_at"]))

    def test_detail_view_triggers_refresh_for_null_check(self):
        """When last_successful_source_check_at is None, attempt_refresh_async is called."""
        with patch("apps.catalog.views.attempt_refresh_async") as mock_trigger:
            # Ensure there is a usable online route so needs_refresh passes.
            PurchaseRoute.objects.create(
                listing=self.listing,
                kind=PurchaseRoute.Kind.ONLINE,
                url=self.listing.canonical_url,
                is_usable=True,
            )
            response = self.client.get(
                reverse("catalog:listing-detail", kwargs={"pk": self.listing.pk})
            )
        self.assertEqual(response.status_code, 200)
        mock_trigger.assert_called_once()

    def test_detail_view_does_not_trigger_refresh_for_fresh_listing(self):
        """When listing is fresh, attempt_refresh_async is NOT called."""
        self.listing.last_successful_source_check_at = timezone.now() - timedelta(hours=1)
        self.listing.save()

        with patch("apps.catalog.views.attempt_refresh_async") as mock_trigger:
            response = self.client.get(
                reverse("catalog:listing-detail", kwargs={"pk": self.listing.pk})
            )
        self.assertEqual(response.status_code, 200)
        mock_trigger.assert_not_called()


# ---------------------------------------------------------------------------
# NFR-04 deterministic fixture-backed integration tests
# ---------------------------------------------------------------------------

class Nfr04MeasurementIntegrationTests(TransactionTestCase):
    """End-to-end detail-view -> daemon thread -> DB attempt measurement."""

    def setUp(self):
        self.client = APIClient()
        self.approved_source = _make_source(domain="nfr04-approved.example.pk", approved=True, extraction_enabled=True)
        self.candidate_source = _make_source(domain="nfr04-candidate.example.pk", approved=False, extraction_enabled=False)

    def _create_listing(self, source, slug, last_checked, with_online_route=True):
        listing = Listing.objects.create(
            source=source,
            canonical_url=f"https://{source.domain}/products/{slug}",
            name=f"Listing {slug}",
            image_url=f"https://{source.domain}/img/{slug}.jpg",
            last_successful_source_check_at=last_checked,
        )
        if with_online_route:
            PurchaseRoute.objects.create(
                listing=listing,
                kind=PurchaseRoute.Kind.ONLINE,
                url=listing.canonical_url,
                label="Buy",
                is_usable=True,
            )
        else:
            PurchaseRoute.objects.create(
                listing=listing,
                kind=PurchaseRoute.Kind.STORE,
                location_text="Lahore",
                label="Store",
                is_usable=True,
            )
        return listing

    def test_nfr04_100_percent_qualifying_detail_views_initiate_refresh_attempt(self):
        stale_ts = timezone.now() - timedelta(hours=25)
        fresh_ts = timezone.now() - timedelta(hours=2)

        qualifying = [
            self._create_listing(self.approved_source, "missing-1", None),
            self._create_listing(self.approved_source, "missing-2", None),
            self._create_listing(self.approved_source, "stale-1", stale_ts),
            self._create_listing(self.approved_source, "stale-2", stale_ts),
        ]
        non_qualifying = [
            self._create_listing(self.approved_source, "fresh-1", fresh_ts),
            self._create_listing(self.approved_source, "store-only", None, with_online_route=False),
            self._create_listing(self.candidate_source, "candidate-1", None),
        ]

        fixture_html = (FIXTURES / "product_jsonld.html").read_text()
        spawned_threads = []
        original_thread_init = threading.Thread.__init__

        def tracking_init(thread_self, *args, **kwargs):
            original_thread_init(thread_self, *args, **kwargs)
            spawned_threads.append(thread_self)

        def fake_fetch(url, **kwargs):
            result = MagicMock()
            result.url = url
            result.text = fixture_html
            result.status_code = 200
            return result

        with (
            patch.object(threading.Thread, "__init__", tracking_init),
            patch("apps.catalog.services.freshness.SafeFetcher") as MockFetcher,
        ):
            MockFetcher.return_value.fetch.side_effect = fake_fetch
            for item in qualifying + non_qualifying:
                resp = self.client.get(reverse("catalog:listing-detail", kwargs={"pk": item.pk}))
                self.assertEqual(resp.status_code, 200)
            for t in spawned_threads:
                t.join(timeout=5)

        denominator = len(qualifying)
        numerator = sum(
            1 for item in qualifying if SourceCheckAttempt.objects.filter(listing=item).count() == 1
        )
        percentage = (numerator / denominator) * 100.0
        self.assertEqual(denominator, 4)
        self.assertEqual(numerator, 4)
        self.assertEqual(percentage, 100.0)

        for item in non_qualifying:
            self.assertEqual(SourceCheckAttempt.objects.filter(listing=item).count(), 0)

    def test_concurrent_detail_views_for_same_listing_record_single_attempt(self):
        listing = self._create_listing(self.approved_source, "concurrent-1", None)
        fixture_html = (FIXTURES / "product_jsonld.html").read_text()
        gate = threading.Event()
        spawned_threads = []
        original_thread_init = threading.Thread.__init__

        def tracking_init(thread_self, *args, **kwargs):
            original_thread_init(thread_self, *args, **kwargs)
            spawned_threads.append(thread_self)

        def slow_fetch(url, **kwargs):
            gate.wait(timeout=3)
            result = MagicMock()
            result.url = url
            result.text = fixture_html
            result.status_code = 200
            return result

        with (
            patch.object(threading.Thread, "__init__", tracking_init),
            patch("apps.catalog.services.freshness.SafeFetcher") as MockFetcher,
        ):
            MockFetcher.return_value.fetch.side_effect = slow_fetch
            r1 = self.client.get(reverse("catalog:listing-detail", kwargs={"pk": listing.pk}))
            r2 = self.client.get(reverse("catalog:listing-detail", kwargs={"pk": listing.pk}))
            self.assertEqual(r1.status_code, 200)
            self.assertEqual(r2.status_code, 200)
            gate.set()
            for t in spawned_threads:
                t.join(timeout=5)

        self.assertEqual(len(spawned_threads), 1)
        self.assertEqual(SourceCheckAttempt.objects.filter(listing=listing).count(), 1)
