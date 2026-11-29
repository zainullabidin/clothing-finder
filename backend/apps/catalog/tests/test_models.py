from django.db import IntegrityError, transaction
from django.test import TestCase
from django.utils import timezone

from apps.catalog.models import Listing, RetailerSource, SourceCheckAttempt


class CatalogModelTests(TestCase):
    def setUp(self):
        self.source = RetailerSource.objects.create(
            name="Fixture Retailer",
            domain="fixture.example.pk",
            access_status=RetailerSource.AccessStatus.APPROVED,
            extraction_enabled=True,
        )

    def test_source_product_url_is_unique(self):
        values = {
            "source": self.source,
            "canonical_url": "https://fixture.example.pk/p/1",
            "image_url": "https://images.example.pk/1.jpg",
        }
        Listing.objects.create(**values)
        with self.assertRaises(IntegrityError), transaction.atomic():
            Listing.objects.create(**values)

    def test_price_and_currency_must_be_present_together(self):
        with self.assertRaises(IntegrityError), transaction.atomic():
            Listing.objects.create(
                source=self.source,
                canonical_url="https://fixture.example.pk/p/2",
                image_url="https://images.example.pk/2.jpg",
                price_amount="100.00",
                currency=None,
            )

    def test_failed_source_check_does_not_change_success_timestamp(self):
        listing = Listing.objects.create(
            source=self.source,
            canonical_url="https://fixture.example.pk/p/3",
            image_url="https://images.example.pk/3.jpg",
        )
        SourceCheckAttempt.objects.create(
            source=self.source,
            listing=listing,
            started_at=timezone.now(),
            completed_at=timezone.now(),
            outcome=SourceCheckAttempt.Outcome.FAILED,
            failure_category="timeout",
        )
        listing.refresh_from_db()
        self.assertIsNone(listing.last_successful_source_check_at)

