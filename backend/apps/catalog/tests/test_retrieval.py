from pathlib import Path

from django.test import TestCase

from apps.catalog.models import (
    Listing,
    ListingFact,
    PurchaseRoute,
    RetailerSource,
    SourceCheckAttempt,
)
from apps.catalog.services.retrieval import persist_extracted_listing


FIXTURES = Path(__file__).parent / "fixtures"


class RetrievalPersistenceTests(TestCase):
    def test_fixture_html_flows_through_extraction_into_postgresql_models(self):
        source = RetailerSource.objects.create(
            name="Fixture Retailer",
            domain="shop.example.pk",
            access_status=RetailerSource.AccessStatus.APPROVED,
            extraction_enabled=True,
        )
        listing = persist_extracted_listing(
            source=source,
            page_url="https://shop.example.pk/products/linen-kurta",
            html=(FIXTURES / "product_jsonld.html").read_text(),
        )

        listing.refresh_from_db()
        self.assertEqual(Listing.objects.count(), 1)
        self.assertEqual(listing.name, "Linen Kurta")
        self.assertEqual(listing.currency, "PKR")
        self.assertEqual(listing.stock_status, Listing.StockStatus.IN_STOCK)
        self.assertIsNotNone(listing.last_successful_source_check_at)
        self.assertEqual(PurchaseRoute.objects.count(), 1)
        self.assertGreater(ListingFact.objects.count(), 0)
        self.assertEqual(
            SourceCheckAttempt.objects.get().outcome,
            SourceCheckAttempt.Outcome.SUCCEEDED,
        )

    def test_unapproved_source_is_rejected_before_persistence(self):
        source = RetailerSource.objects.create(
            name="Candidate Retailer",
            domain="candidate.example.pk",
        )
        with self.assertRaises(PermissionError):
            persist_extracted_listing(
                source=source,
                page_url="https://candidate.example.pk/p/1",
                html=(FIXTURES / "product_jsonld.html").read_text(),
            )
        self.assertFalse(Listing.objects.exists())
