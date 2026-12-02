import uuid

from django.urls import reverse
from rest_framework.test import APITestCase

from apps.catalog.models import Listing, ListingFact, PurchaseRoute, RetailerSource


class ListingComparisonApiTests(APITestCase):
    def setUp(self):
        self.source = RetailerSource.objects.create(
            name="Sapphire Fixture",
            domain="sapphire.example.pk",
            access_status=RetailerSource.AccessStatus.APPROVED,
            extraction_enabled=True,
        )
        self.item1 = Listing.objects.create(
            source=self.source,
            canonical_url="https://sapphire.example.pk/p/kurta-1",
            name="Printed Lawn Kurta",
            image_url="https://images.example.pk/kurta1.jpg",
            price_amount="3490.00",
            currency="PKR",
            stock_status=Listing.StockStatus.IN_STOCK,
        )
        PurchaseRoute.objects.create(
            listing=self.item1,
            kind=PurchaseRoute.Kind.ONLINE,
            url=self.item1.canonical_url,
            label="Buy online",
            is_usable=True,
        )
        ListingFact.objects.create(
            listing=self.item1,
            field_name="available_sizes",
            value=["S", "M", "L"],
            source_url=self.item1.canonical_url,
            extraction_method="jsonld",
        )

        self.item2 = Listing.objects.create(
            source=self.source,
            canonical_url="https://sapphire.example.pk/p/shirt-2",
            name=None,
            image_url="https://images.example.pk/shirt2.jpg",
            price_amount="25.00",
            currency="USD",
            stock_status=Listing.StockStatus.UNKNOWN,
        )
        PurchaseRoute.objects.create(
            listing=self.item2,
            kind=PurchaseRoute.Kind.STORE,
            location_text="Packages Mall, Lahore",
            label="Store",
            is_usable=True,
        )

        self.item3 = Listing.objects.create(
            source=self.source,
            canonical_url="https://sapphire.example.pk/p/trouser-3",
            name="Cotton Trouser",
            image_url="https://images.example.pk/trouser3.jpg",
            price_amount=None,
            currency=None,
            stock_status=Listing.StockStatus.OUT_OF_STOCK,
        )
        PurchaseRoute.objects.create(
            listing=self.item3,
            kind=PurchaseRoute.Kind.ONLINE,
            url=self.item3.canonical_url,
            label="Buy online",
            is_usable=True,
        )

        self.item4 = Listing.objects.create(
            source=self.source,
            canonical_url="https://sapphire.example.pk/p/jacket-4",
            name="Denim Jacket",
            image_url="https://images.example.pk/jacket4.jpg",
            price_amount="6500.00",
            currency="PKR",
            stock_status=Listing.StockStatus.IN_STOCK,
        )
        PurchaseRoute.objects.create(
            listing=self.item4,
            kind=PurchaseRoute.Kind.ONLINE,
            url=self.item4.canonical_url,
            label="Buy online",
            is_usable=True,
        )

        self.ineligible_shoes = Listing.objects.create(
            source=self.source,
            canonical_url="https://sapphire.example.pk/p/shoes-5",
            name="Leather Shoes",
            image_url="https://images.example.pk/shoes5.jpg",
            price_amount="4500.00",
            currency="PKR",
            stock_status=Listing.StockStatus.IN_STOCK,
        )
        PurchaseRoute.objects.create(
            listing=self.ineligible_shoes,
            kind=PurchaseRoute.Kind.ONLINE,
            url=self.ineligible_shoes.canonical_url,
            label="Buy online",
            is_usable=True,
        )

    def test_guest_can_compare_up_to_three_items_with_truthful_fields(self):
        response = self.client.post(
            reverse("catalog:listing-compare"),
            {
                "listing_ids": [
                    str(self.item1.id),
                    str(self.item2.id),
                    str(self.item3.id),
                ]
            },
            format="json",
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["max_items"], 3)
        self.assertEqual(response.data["count"], 3)

        first, second, third = response.data["items"]
        self.assertTrue(first["is_available"])
        self.assertEqual(first["name_display"], "Printed Lawn Kurta")
        self.assertEqual(first["price_display"], "PKR 3490.00")
        self.assertEqual(first["available_sizes"], ["S", "M", "L"])
        self.assertEqual(first["available_sizes_display"], "S, M, L")
        self.assertEqual(first["stock"]["display"], "In Stock")
        self.assertEqual(first["retailer"], "Sapphire Fixture")

        # Item 2: missing name & sizes -> Unavailable; foreign currency preserved; UNKNOWN stock -> NA
        self.assertEqual(second["name_display"], "Unavailable")
        self.assertEqual(second["price_display"], "USD 25.00")
        self.assertEqual(second["available_sizes_display"], "Unavailable")
        self.assertEqual(second["stock"]["display"], "NA")
        self.assertIn("name", second["missing_fields"])
        self.assertIn("available_sizes", second["missing_fields"])

        # Item 3: missing price -> Unavailable; OUT_OF_STOCK -> Out of Stock
        self.assertEqual(third["price_display"], "Unavailable")
        self.assertEqual(third["stock"]["display"], "Out of Stock")

    def test_fourth_item_is_rejected_with_400(self):
        response = self.client.post(
            reverse("catalog:listing-compare"),
            {
                "listing_ids": [
                    str(self.item1.id),
                    str(self.item2.id),
                    str(self.item3.id),
                    str(self.item4.id),
                ]
            },
            format="json",
        )
        self.assertEqual(response.status_code, 400)

    def test_empty_comparison_returns_empty_list(self):
        response = self.client.post(
            reverse("catalog:listing-compare"),
            {"listing_ids": []},
            format="json",
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["count"], 0)
        self.assertEqual(response.data["items"], [])

    def test_missing_or_ineligible_listing_marked_unavailable_without_substitution(self):
        missing_id = uuid.uuid4()
        response = self.client.post(
            reverse("catalog:listing-compare"),
            {"listing_ids": [str(self.ineligible_shoes.id), str(missing_id)]},
            format="json",
        )
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["count"], 2)
        for item in response.data["items"]:
            self.assertFalse(item["is_available"])
            self.assertEqual(item["name_display"], "Unavailable")
            self.assertEqual(item["price_display"], "Unavailable")
            self.assertEqual(item["available_sizes_display"], "Unavailable")
            self.assertEqual(item["retailer"], "Unavailable")
            self.assertEqual(item["stock"]["display"], "NA")
            self.assertIsNotNone(item["unavailable_reason"])
