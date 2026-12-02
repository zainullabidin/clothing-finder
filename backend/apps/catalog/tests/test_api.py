from datetime import datetime, timezone

from django.urls import reverse
from rest_framework.test import APITestCase

from apps.catalog.models import Listing, PurchaseRoute, RetailerSource


class ListingApiTests(APITestCase):
    def setUp(self):
        self.source = RetailerSource.objects.create(
            name="Fixture Retailer",
            domain="fixture.example.pk",
            access_status=RetailerSource.AccessStatus.APPROVED,
            extraction_enabled=True,
        )
        self.listing = Listing.objects.create(
            source=self.source,
            canonical_url="https://fixture.example.pk/products/linen-kurta",
            name="Linen Kurta",
            image_url="https://images.example.pk/linen-kurta.jpg",
            price_amount="2499.00",
            currency="PKR",
            stock_status=Listing.StockStatus.UNKNOWN,
            retailer_updated_at=datetime(2026, 11, 20, tzinfo=timezone.utc),
            has_conflicts=True,
        )
        PurchaseRoute.objects.create(
            listing=self.listing,
            kind=PurchaseRoute.Kind.ONLINE,
            url=self.listing.canonical_url,
            label="Buy from Fixture Retailer",
            is_usable=True,
        )
        PurchaseRoute.objects.create(
            listing=self.listing,
            kind=PurchaseRoute.Kind.STORE,
            location_text="MM Alam Road, Lahore",
            label="Lahore store",
            is_usable=True,
        )

    def test_guest_list_contract_and_pagination_cap(self):
        response = self.client.get(reverse("catalog:listing-list"), {"page_size": 100})
        self.assertEqual(response.status_code, 200)
        self.assertEqual(len(response.data["results"]), 1)
        result = response.data["results"][0]
        self.assertEqual(result["price"], {"amount": "2499.00", "currency": "PKR"})
        self.assertEqual(result["stock"], {"status": "UNKNOWN", "display": "NA"})
        self.assertTrue(result["has_conflicts"])

    def test_detail_includes_routes_maps_link_missing_fields_and_formatted_date(self):
        response = self.client.get(
            reverse("catalog:listing-detail", kwargs={"pk": self.listing.pk})
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["last_updated_date"], "20 Nov 2026")
        self.assertIn("description", response.data["missing_fields"])
        routes = response.data["purchase_routes"]
        self.assertEqual(len(routes), 2)
        self.assertTrue(routes[1]["external_maps_url"].startswith("https://www.google.com/maps/search/"))

    def test_empty_and_unknown_detail_responses_are_truthful(self):
        Listing.objects.all().delete()
        empty = self.client.get(reverse("catalog:listing-list"))
        missing = self.client.get(
            reverse("catalog:listing-detail", kwargs={"pk": self.listing.pk})
        )
        self.assertEqual(empty.status_code, 200)
        self.assertEqual(empty.data["results"], [])
        self.assertEqual(missing.status_code, 404)
