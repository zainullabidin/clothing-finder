from django.test import TestCase

from apps.catalog.models import Listing, PurchaseRoute, RetailerSource
from apps.catalog.services.search import get_eligible_listing_candidates


class CatalogSearchGatewayTests(TestCase):
    def setUp(self):
        self.source = RetailerSource.objects.create(
            name="Fixture Retailer",
            domain="fixture.example.pk",
            access_status=RetailerSource.AccessStatus.APPROVED,
            extraction_enabled=True,
        )

    def test_excludes_listings_missing_image_route_or_out_of_scope_terms(self):
        eligible = Listing.objects.create(
            source=self.source,
            canonical_url="https://fixture.example.pk/p/kurta",
            name="Linen Kurta",
            image_url="https://images.example.pk/kurta.jpg",
            price_amount="2499.00",
            currency="PKR",
            stock_status=Listing.StockStatus.IN_STOCK,
        )
        PurchaseRoute.objects.create(
            listing=eligible,
            kind=PurchaseRoute.Kind.ONLINE,
            url=eligible.canonical_url,
            is_usable=True,
        )

        # Missing usable purchase route
        no_route = Listing.objects.create(
            source=self.source,
            canonical_url="https://fixture.example.pk/p/no-route",
            name="Cotton Tunic",
            image_url="https://images.example.pk/tunic.jpg",
        )
        PurchaseRoute.objects.create(
            listing=no_route,
            kind=PurchaseRoute.Kind.ONLINE,
            url=no_route.canonical_url,
            is_usable=False,
        )

        # Excluded non-clothing item (shoes)
        shoes = Listing.objects.create(
            source=self.source,
            canonical_url="https://fixture.example.pk/p/shoes",
            name="Leather Formal Shoes",
            image_url="https://images.example.pk/shoes.jpg",
        )
        PurchaseRoute.objects.create(
            listing=shoes,
            kind=PurchaseRoute.Kind.ONLINE,
            url=shoes.canonical_url,
            is_usable=True,
        )

        # Missing image URL
        no_image = Listing.objects.create(
            source=self.source,
            canonical_url="https://fixture.example.pk/p/no-image",
            name="Plain Shirt",
            image_url="",
        )
        PurchaseRoute.objects.create(
            listing=no_image,
            kind=PurchaseRoute.Kind.ONLINE,
            url=no_image.canonical_url,
            is_usable=True,
        )

        candidates = get_eligible_listing_candidates()
        self.assertEqual([str(c.id) for c in candidates], [str(eligible.id)])
        self.assertEqual(candidates[0].serialized["price"], {"amount": "2499.00", "currency": "PKR"})
