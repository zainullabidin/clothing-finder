import uuid

from django.contrib.auth import get_user_model
from django.urls import reverse
from rest_framework.test import APITestCase
from rest_framework_simplejwt.tokens import RefreshToken

from apps.catalog.models import Listing, PurchaseRoute, RetailerSource
from apps.wardrobe.models import Favourite


class FavouriteApiTests(APITestCase):
    def setUp(self):
        User = get_user_model()
        self.user_a = User.objects.create_user(
            email="usera@example.com",
            password="StrongPassword123!",
        )
        self.user_b = User.objects.create_user(
            email="userb@example.com",
            password="StrongPassword123!",
        )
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
            stock_status=Listing.StockStatus.IN_STOCK,
        )
        PurchaseRoute.objects.create(
            listing=self.listing,
            kind=PurchaseRoute.Kind.ONLINE,
            url=self.listing.canonical_url,
            label="Buy from Fixture Retailer",
            is_usable=True,
        )
        self.out_of_stock_listing = Listing.objects.create(
            source=self.source,
            canonical_url="https://fixture.example.pk/products/cotton-shirt",
            name="Cotton Shirt",
            image_url="https://images.example.pk/cotton-shirt.jpg",
            price_amount="1999.00",
            currency="PKR",
            stock_status=Listing.StockStatus.OUT_OF_STOCK,
        )

    def _auth(self, user):
        token = str(RefreshToken.for_user(user).access_token)
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {token}")

    def test_guest_access_is_denied_on_all_favourite_endpoints(self):
        self.client.credentials()
        list_resp = self.client.get(reverse("wardrobe:favourite-list"))
        create_resp = self.client.post(
            reverse("wardrobe:favourite-list"),
            {"listing_id": str(self.listing.id)},
            format="json",
        )
        delete_resp = self.client.delete(
            reverse("wardrobe:favourite-detail", kwargs={"pk": uuid.uuid4()})
        )
        self.assertEqual(list_resp.status_code, 401)
        self.assertEqual(create_resp.status_code, 401)
        self.assertEqual(delete_resp.status_code, 401)

    def test_authenticated_user_can_create_and_list_favourites_with_listing_contract(self):
        self._auth(self.user_a)
        create_resp = self.client.post(
            reverse("wardrobe:favourite-list"),
            {"listing_id": str(self.listing.id)},
            format="json",
        )
        self.assertEqual(create_resp.status_code, 201)
        self.assertEqual(create_resp.data["listing_id"], str(self.listing.id))
        self.assertEqual(create_resp.data["listing"]["name"], "Linen Kurta")
        self.assertEqual(
            create_resp.data["listing"]["price"],
            {"amount": "2499.00", "currency": "PKR"},
        )

        # Out-of-stock listing remains visible as a favourite with its status (AC-09.6)
        self.client.post(
            reverse("wardrobe:favourite-list"),
            {"listing_id": str(self.out_of_stock_listing.id)},
            format="json",
        )
        list_resp = self.client.get(reverse("wardrobe:favourite-list"))
        self.assertEqual(list_resp.status_code, 200)
        self.assertEqual(len(list_resp.data["results"]), 2)
        statuses = {item["listing"]["stock"]["status"] for item in list_resp.data["results"]}
        self.assertEqual(statuses, {"IN_STOCK", "OUT_OF_STOCK"})

    def test_duplicate_addition_does_not_create_duplicate_record(self):
        self._auth(self.user_a)
        first = self.client.post(
            reverse("wardrobe:favourite-list"),
            {"listing_id": str(self.listing.id)},
            format="json",
        )
        second = self.client.post(
            reverse("wardrobe:favourite-list"),
            {"listing_id": str(self.listing.id)},
            format="json",
        )
        self.assertEqual(first.status_code, 201)
        self.assertEqual(second.status_code, 200)
        self.assertEqual(first.data["id"], second.data["id"])
        self.assertEqual(
            Favourite.objects.filter(user=self.user_a, listing=self.listing).count(),
            1,
        )

    def test_user_isolation_prevents_listing_or_deleting_another_users_favourite(self):
        fav_a = Favourite.objects.create(user=self.user_a, listing=self.listing)
        self._auth(self.user_b)

        list_b = self.client.get(reverse("wardrobe:favourite-list"))
        self.assertEqual(list_b.status_code, 200)
        self.assertEqual(list_b.data["results"], [])

        delete_b = self.client.delete(
            reverse("wardrobe:favourite-detail", kwargs={"pk": fav_a.id})
        )
        self.assertEqual(delete_b.status_code, 404)
        self.assertTrue(Favourite.objects.filter(pk=fav_a.id).exists())

    def test_authenticated_user_can_remove_own_favourite_and_retry_is_safe(self):
        fav_a = Favourite.objects.create(user=self.user_a, listing=self.listing)
        self._auth(self.user_a)

        first_delete = self.client.delete(
            reverse("wardrobe:favourite-detail", kwargs={"pk": fav_a.id})
        )
        second_delete = self.client.delete(
            reverse("wardrobe:favourite-detail", kwargs={"pk": fav_a.id})
        )
        self.assertEqual(first_delete.status_code, 204)
        self.assertEqual(second_delete.status_code, 404)
        self.assertFalse(Favourite.objects.filter(pk=fav_a.id).exists())

    def test_invalid_or_missing_listing_id_returns_400(self):
        self._auth(self.user_a)
        bad_uuid = self.client.post(
            reverse("wardrobe:favourite-list"),
            {"listing_id": "not-a-uuid"},
            format="json",
        )
        missing_listing = self.client.post(
            reverse("wardrobe:favourite-list"),
            {"listing_id": str(uuid.uuid4())},
            format="json",
        )
        empty_payload = self.client.post(
            reverse("wardrobe:favourite-list"),
            {},
            format="json",
        )
        self.assertEqual(bad_uuid.status_code, 400)
        self.assertEqual(missing_listing.status_code, 400)
        self.assertEqual(empty_payload.status_code, 400)

    def test_deleted_account_cannot_recreate_or_sync_favourites(self):
        fav = Favourite.objects.create(user=self.user_a, listing=self.listing)
        self._auth(self.user_a)
        self.user_a.delete()

        list_resp = self.client.get(reverse("wardrobe:favourite-list"))
        create_resp = self.client.post(
            reverse("wardrobe:favourite-list"),
            {"listing_id": str(self.listing.id)},
            format="json",
        )
        delete_resp = self.client.delete(
            reverse("wardrobe:favourite-detail", kwargs={"pk": fav.id})
        )
        self.assertEqual(list_resp.status_code, 401)
        self.assertEqual(create_resp.status_code, 401)
        self.assertEqual(delete_resp.status_code, 401)
        self.assertFalse(Favourite.objects.filter(pk=fav.id).exists())
