from datetime import datetime, timezone

from django.core.management.base import BaseCommand
from django.db import transaction

from apps.catalog.models import Listing, ListingFact, PurchaseRoute, RetailerSource


class Command(BaseCommand):
    help = "Load deterministic, clearly labelled S-02 local demonstration fixtures."

    @transaction.atomic
    def handle(self, *args, **options):
        source, _ = RetailerSource.objects.update_or_create(
            domain="fixture.clothingfinder.invalid",
            defaults={
                "name": "Clothing Finder Fixture Retailer",
                "access_status": RetailerSource.AccessStatus.APPROVED,
                "extraction_enabled": True,
                "approval_reference": "Local deterministic S-02 fixture only",
                "limitations": "Not a real retailer; never used for external extraction.",
            },
        )
        for name, domain in (
            ("SAPPHIRE", "pk.sapphireonline.pk"),
            ("Outfitters", "outfitters.com.pk"),
            ("Khaadi", "pk.khaadi.com"),
        ):
            RetailerSource.objects.update_or_create(
                domain=domain,
                defaults={
                    "name": name,
                    "access_status": RetailerSource.AccessStatus.CANDIDATE,
                    "extraction_enabled": False,
                    "limitations": "Live extraction requires separate human approval.",
                },
            )

        first = self._listing(
            source,
            slug="linen-kurta",
            name="Fixture Linen Kurta",
            image="http://127.0.0.1:8000/api/v1/fixture-images/linen-kurta.png",
            price="2499.00",
            currency="PKR",
            stock=Listing.StockStatus.IN_STOCK,
            updated=datetime(2026, 11, 20, tzinfo=timezone.utc),
            conflicts=False,
        )
        self._online_route(first)

        second = self._listing(
            source,
            slug="cotton-shirt",
            name="Fixture Cotton Shirt",
            image="http://127.0.0.1:8000/api/v1/fixture-images/cotton-shirt.png",
            price=None,
            currency=None,
            stock=Listing.StockStatus.UNKNOWN,
            updated=None,
            conflicts=True,
        )
        PurchaseRoute.objects.update_or_create(
            listing=second,
            kind=PurchaseRoute.Kind.STORE,
            defaults={
                "location_text": "MM Alam Road, Lahore",
                "label": "Fixture Lahore store",
                "is_usable": True,
                "source_url": second.canonical_url,
            },
        )
        ListingFact.objects.update_or_create(
            listing=second,
            field_name="price_amount",
            extraction_method="fixture_conflict",
            defaults={
                "value": ["1800", "2000"],
                "source_url": second.canonical_url,
                "is_conflicting": True,
            },
        )
        self.stdout.write(self.style.SUCCESS("S-02 local fixtures loaded; no network used."))

    def _listing(self, source, *, slug, name, image, price, currency, stock, updated, conflicts):
        listing, _ = Listing.objects.update_or_create(
            source=source,
            canonical_url=f"https://fixture.clothingfinder.invalid/products/{slug}",
            defaults={
                "name": name,
                "image_url": image,
                "price_amount": price,
                "currency": currency,
                "stock_status": stock,
                "retailer_updated_at": updated,
                "has_conflicts": conflicts,
            },
        )
        return listing

    def _online_route(self, listing):
        PurchaseRoute.objects.update_or_create(
            listing=listing,
            kind=PurchaseRoute.Kind.ONLINE,
            defaults={
                "url": listing.canonical_url,
                "label": "Open fixture purchase route",
                "is_usable": True,
                "source_url": listing.canonical_url,
            },
        )
