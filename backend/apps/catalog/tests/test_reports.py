import uuid

from django.contrib import admin
from django.contrib.auth import get_user_model
from django.test import TestCase
from rest_framework.test import APIClient

from apps.catalog.admin import ListingReportAdmin
from apps.catalog.models import Listing, ListingReport, PurchaseRoute, RetailerSource

User = get_user_model()


class ListingReportTests(TestCase):
    def setUp(self):
        self.client = APIClient()
        self.user = User.objects.create_user(
            email="reporter@example.com",
            password="StrongPassword123!",
        )
        self.source = RetailerSource.objects.create(
            name="Sapphire",
            domain="sapphire.example.pk",
            access_status=RetailerSource.AccessStatus.APPROVED,
            extraction_enabled=True,
        )
        self.unapproved_source = RetailerSource.objects.create(
            name="Unapproved Shop",
            domain="unapproved.example.pk",
            access_status=RetailerSource.AccessStatus.CANDIDATE,
            extraction_enabled=False,
        )
        self.clothing = Listing.objects.create(
            source=self.source,
            canonical_url="https://sapphire.example.pk/p/kurta-1",
            name="Embroidered Lawn Kurta",
            image_url="https://images.example.pk/kurta1.jpg",
            price_amount="4500.00",
            currency="PKR",
            stock_status=Listing.StockStatus.IN_STOCK,
        )
        PurchaseRoute.objects.create(
            listing=self.clothing,
            kind=PurchaseRoute.Kind.ONLINE,
            label="Buy online",
            url=self.clothing.canonical_url,
            is_usable=True,
        )

        self.shoes = Listing.objects.create(
            source=self.source,
            canonical_url="https://sapphire.example.pk/p/shoes-1",
            name="Leather Block Heels Shoes",
            image_url="https://images.example.pk/shoes1.jpg",
            price_amount="5500.00",
            currency="PKR",
            stock_status=Listing.StockStatus.IN_STOCK,
        )
        PurchaseRoute.objects.create(
            listing=self.shoes,
            kind=PurchaseRoute.Kind.ONLINE,
            label="Buy online",
            url=self.shoes.canonical_url,
            is_usable=True,
        )

        self.accessories = Listing.objects.create(
            source=self.source,
            canonical_url="https://sapphire.example.pk/p/bag-1",
            name="Canvas Tote Bag",
            image_url="https://images.example.pk/bag1.jpg",
            price_amount="3200.00",
            currency="PKR",
            stock_status=Listing.StockStatus.IN_STOCK,
        )
        PurchaseRoute.objects.create(
            listing=self.accessories,
            kind=PurchaseRoute.Kind.ONLINE,
            label="Buy online",
            url=self.accessories.canonical_url,
            is_usable=True,
        )

        self.ineligible_no_route = Listing.objects.create(
            source=self.source,
            canonical_url="https://sapphire.example.pk/p/no-route",
            name="Cotton Shirt",
            image_url="https://images.example.pk/shirt.jpg",
        )
        self.ineligible_source = Listing.objects.create(
            source=self.unapproved_source,
            canonical_url="https://unapproved.example.pk/p/kurta-2",
            name="Unapproved Kurta",
            image_url="https://images.example.pk/kurta2.jpg",
        )
        PurchaseRoute.objects.create(
            listing=self.ineligible_source,
            kind=PurchaseRoute.Kind.ONLINE,
            label="Buy online",
            url=self.ineligible_source.canonical_url,
            is_usable=True,
        )

    def test_anonymous_submission_rejected(self):
        response = self.client.post(
            f"/api/v1/listings/{self.clothing.id}/report/",
            {"details": "Price is outdated."},
            format="json",
        )
        self.assertEqual(response.status_code, 401)
        self.assertEqual(ListingReport.objects.count(), 0)

    def test_authenticated_submission_succeeds_and_persists(self):
        self.client.force_authenticate(user=self.user)
        response = self.client.post(
            f"/api/v1/listings/{self.clothing.id}/report/",
            {"details": "Price shown is PKR 4500 but retailer site lists PKR 5200."},
            format="json",
        )
        self.assertEqual(response.status_code, 201)
        data = response.json()
        self.assertEqual(data["listing_id"], str(self.clothing.id))
        self.assertEqual(data["listing_name"], "Embroidered Lawn Kurta")
        self.assertEqual(
            data["details"],
            "Price shown is PKR 4500 but retailer site lists PKR 5200.",
        )
        self.assertIn("created_at", data)
        self.assertIn("original retailer remains responsible", data["message"].lower())
        self.assertNotIn("corrected", data["message"].lower().replace("correcting", ""))

        report = ListingReport.objects.get()
        self.assertEqual(report.listing_id, self.clothing.id)
        self.assertEqual(report.reporter_id, self.user.id)
        self.assertIsNotNone(report.created_at)

    def test_shoes_and_accessories_rejected(self):
        self.client.force_authenticate(user=self.user)
        for item in (self.shoes, self.accessories):
            response = self.client.post(
                f"/api/v1/listings/{item.id}/report/",
                {"details": "Wrong price."},
                format="json",
            )
            self.assertEqual(response.status_code, 400)
        self.assertEqual(ListingReport.objects.count(), 0)

    def test_ineligible_and_missing_listing_rejected(self):
        self.client.force_authenticate(user=self.user)
        for item in (self.ineligible_no_route, self.ineligible_source):
            response = self.client.post(
                f"/api/v1/listings/{item.id}/report/",
                {"details": "Wrong stock."},
                format="json",
            )
            self.assertEqual(response.status_code, 400)

        missing_resp = self.client.post(
            f"/api/v1/listings/{uuid.uuid4()}/report/",
            {"details": "Missing listing."},
            format="json",
        )
        self.assertEqual(missing_resp.status_code, 404)
        self.assertEqual(ListingReport.objects.count(), 0)

    def test_invalid_blank_or_missing_details_rejected(self):
        self.client.force_authenticate(user=self.user)
        for payload in ({}, {"details": "   "}, {"details": ""}):
            response = self.client.post(
                f"/api/v1/listings/{self.clothing.id}/report/",
                payload,
                format="json",
            )
            self.assertEqual(response.status_code, 400)
        self.assertEqual(ListingReport.objects.count(), 0)

    def test_django_admin_registration(self):
        self.assertIn(ListingReport, admin.site._registry)
        model_admin = admin.site._registry[ListingReport]
        self.assertIsInstance(model_admin, ListingReportAdmin)
        self.assertIn("listing", model_admin.list_display)
        self.assertIn("reporter", model_admin.list_display)
        self.assertIn("created_at", model_admin.list_display)
