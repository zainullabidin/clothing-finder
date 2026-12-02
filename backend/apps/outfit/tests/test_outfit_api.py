import uuid

from django.contrib.auth import get_user_model
from django.test import TestCase
from rest_framework.test import APIClient

from apps.catalog.models import Listing, RetailerSource

User = get_user_model()


def make_source(*, access_status=RetailerSource.AccessStatus.APPROVED, extraction_enabled=True):
    domain = f"test-{uuid.uuid4().hex[:8]}.example.com"
    return RetailerSource.objects.create(
        name="Test Retailer",
        domain=domain,
        access_status=access_status,
        extraction_enabled=extraction_enabled,
    )


def make_listing(source, *, name="Test Item"):
    return Listing.objects.create(
        source=source,
        canonical_url=f"https://{source.domain}/item/{uuid.uuid4().hex}",
        image_url=f"https://{source.domain}/img.jpg",
        name=name,
        price_amount="1000.00",
        currency="PKR",
    )


def make_user(email=None):
    email = email or f"user_{uuid.uuid4().hex[:6]}@example.com"
    return User.objects.create_user(email=email, password="TestPass123!")


def authed_client(user):
    from rest_framework_simplejwt.tokens import RefreshToken
    client = APIClient()
    token = RefreshToken.for_user(user)
    client.credentials(HTTP_AUTHORIZATION=f"Bearer {token.access_token}")
    return client


class OutfitCreateRetrieveTest(TestCase):
    def setUp(self):
        self.user = make_user()
        self.client = authed_client(self.user)

    def test_create_outfit_default_name(self):
        resp = self.client.post("/api/v1/outfit/", {}, format="json")
        self.assertEqual(resp.status_code, 201)
        data = resp.json()
        self.assertEqual(data["name"], "My Outfit")
        self.assertEqual(data["item_count"], 0)
        self.assertIn("id", data)

    def test_create_outfit_custom_name(self):
        resp = self.client.post("/api/v1/outfit/", {"name": "Summer Look"}, format="json")
        self.assertEqual(resp.status_code, 201)
        self.assertEqual(resp.json()["name"], "Summer Look")

    def test_list_outfits_empty(self):
        resp = self.client.get("/api/v1/outfit/")
        self.assertEqual(resp.status_code, 200)
        self.assertEqual(resp.json()["results"], [])

    def test_list_outfits_returns_own_only(self):
        self.client.post("/api/v1/outfit/", {"name": "My Look"}, format="json")
        other = make_user()
        other_client = authed_client(other)
        other_client.post("/api/v1/outfit/", {"name": "Other Look"}, format="json")
        resp = self.client.get("/api/v1/outfit/")
        self.assertEqual(resp.status_code, 200)
        names = [o["name"] for o in resp.json()["results"]]
        self.assertIn("My Look", names)
        self.assertNotIn("Other Look", names)

    def test_retrieve_outfit_by_id(self):
        create_resp = self.client.post("/api/v1/outfit/", {"name": "Detail Test"}, format="json")
        outfit_id = create_resp.json()["id"]
        resp = self.client.get(f"/api/v1/outfit/{outfit_id}/")
        self.assertEqual(resp.status_code, 200)
        self.assertEqual(resp.json()["id"], outfit_id)

    def test_cannot_retrieve_other_users_outfit(self):
        other = make_user()
        resp = authed_client(other).post("/api/v1/outfit/", {}, format="json")
        outfit_id = resp.json()["id"]
        my_resp = self.client.get(f"/api/v1/outfit/{outfit_id}/")
        self.assertEqual(my_resp.status_code, 404)

    def test_delete_outfit(self):
        create_resp = self.client.post("/api/v1/outfit/", {}, format="json")
        outfit_id = create_resp.json()["id"]
        del_resp = self.client.delete(f"/api/v1/outfit/{outfit_id}/")
        self.assertEqual(del_resp.status_code, 204)
        self.assertEqual(self.client.get(f"/api/v1/outfit/{outfit_id}/").status_code, 404)

    def test_cannot_delete_other_users_outfit(self):
        other = make_user()
        resp = authed_client(other).post("/api/v1/outfit/", {}, format="json")
        outfit_id = resp.json()["id"]
        self.assertEqual(self.client.delete(f"/api/v1/outfit/{outfit_id}/").status_code, 404)

    def test_unauthenticated_requests_rejected(self):
        c = APIClient()
        self.assertEqual(c.get("/api/v1/outfit/").status_code, 401)
        self.assertEqual(c.post("/api/v1/outfit/", {}).status_code, 401)


class OutfitItemAddRemoveTest(TestCase):
    def setUp(self):
        self.user = make_user()
        self.client = authed_client(self.user)
        self.source = make_source()
        self.listing = make_listing(self.source)
        resp = self.client.post("/api/v1/outfit/", {"name": "Test Outfit"}, format="json")
        self.outfit_id = resp.json()["id"]

    def test_add_item_to_outfit(self):
        resp = self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(self.listing.id)},
            format="json",
        )
        self.assertEqual(resp.status_code, 201)
        data = resp.json()
        self.assertEqual(data["item_count"], 1)
        self.assertEqual(data["items"][0]["listing"]["id"], str(self.listing.id))

    def test_add_duplicate_item_idempotent(self):
        self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(self.listing.id)},
            format="json",
        )
        resp = self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(self.listing.id)},
            format="json",
        )
        self.assertEqual(resp.status_code, 200)
        self.assertEqual(resp.json()["item_count"], 1)

    def test_add_ineligible_listing_rejected(self):
        ineligible_source = make_source(extraction_enabled=False)
        ineligible_listing = make_listing(ineligible_source)
        resp = self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(ineligible_listing.id)},
            format="json",
        )
        self.assertEqual(resp.status_code, 400)

    def test_add_nonexistent_listing_rejected(self):
        resp = self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(uuid.uuid4())},
            format="json",
        )
        self.assertEqual(resp.status_code, 400)

    def test_remove_item_from_outfit(self):
        add_resp = self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(self.listing.id)},
            format="json",
        )
        item_id = add_resp.json()["items"][0]["id"]
        del_resp = self.client.delete(
            f"/api/v1/outfit/{self.outfit_id}/items/{item_id}/"
        )
        self.assertEqual(del_resp.status_code, 204)
        outfit_resp = self.client.get(f"/api/v1/outfit/{self.outfit_id}/")
        self.assertEqual(outfit_resp.json()["item_count"], 0)

    def test_cannot_add_to_other_users_outfit(self):
        other = make_user()
        resp = authed_client(other).post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(self.listing.id)},
            format="json",
        )
        self.assertEqual(resp.status_code, 404)

    def test_cannot_remove_from_other_users_outfit(self):
        add_resp = self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(self.listing.id)},
            format="json",
        )
        item_id = add_resp.json()["items"][0]["id"]
        other = make_user()
        resp = authed_client(other).delete(
            f"/api/v1/outfit/{self.outfit_id}/items/{item_id}/"
        )
        self.assertEqual(resp.status_code, 404)

    def test_outfit_preserves_unaffected_items_on_remove(self):
        source2 = make_source()
        listing2 = make_listing(source2)
        self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(self.listing.id)},
            format="json",
        )
        add_resp = self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(listing2.id)},
            format="json",
        )
        item_id_1 = next(
            i["id"] for i in add_resp.json()["items"] if i["listing"]["id"] == str(self.listing.id)
        )
        self.client.delete(f"/api/v1/outfit/{self.outfit_id}/items/{item_id_1}/")
        outfit_resp = self.client.get(f"/api/v1/outfit/{self.outfit_id}/")
        self.assertEqual(outfit_resp.json()["item_count"], 1)
        remaining_ids = [i["listing"]["id"] for i in outfit_resp.json()["items"]]
        self.assertIn(str(listing2.id), remaining_ids)
        self.assertNotIn(str(self.listing.id), remaining_ids)


class OutfitItemReplaceTest(TestCase):
    def setUp(self):
        self.user = make_user()
        self.client = authed_client(self.user)
        self.source = make_source()
        self.listing = make_listing(self.source)
        resp = self.client.post("/api/v1/outfit/", {}, format="json")
        self.outfit_id = resp.json()["id"]
        add_resp = self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(self.listing.id)},
            format="json",
        )
        self.item_id = add_resp.json()["items"][0]["id"]

    def test_replace_item_with_different_listing(self):
        new_listing = make_listing(self.source)
        resp = self.client.patch(
            f"/api/v1/outfit/{self.outfit_id}/items/{self.item_id}/replace/",
            {"new_listing_id": str(new_listing.id)},
            format="json",
        )
        self.assertEqual(resp.status_code, 200)
        ids = [i["listing"]["id"] for i in resp.json()["items"]]
        self.assertIn(str(new_listing.id), ids)
        self.assertNotIn(str(self.listing.id), ids)

    def test_replace_with_same_listing_is_no_op(self):
        resp = self.client.patch(
            f"/api/v1/outfit/{self.outfit_id}/items/{self.item_id}/replace/",
            {"new_listing_id": str(self.listing.id)},
            format="json",
        )
        self.assertEqual(resp.status_code, 200)
        ids = [i["listing"]["id"] for i in resp.json()["items"]]
        self.assertIn(str(self.listing.id), ids)
        self.assertEqual(resp.json()["item_count"], 1)

    def test_replace_with_ineligible_listing_rejected(self):
        ineligible_source = make_source(extraction_enabled=False)
        ineligible = make_listing(ineligible_source)
        resp = self.client.patch(
            f"/api/v1/outfit/{self.outfit_id}/items/{self.item_id}/replace/",
            {"new_listing_id": str(ineligible.id)},
            format="json",
        )
        self.assertEqual(resp.status_code, 400)

    def test_replace_cannot_modify_other_users_outfit(self):
        other = make_user()
        new_listing = make_listing(self.source)
        resp = authed_client(other).patch(
            f"/api/v1/outfit/{self.outfit_id}/items/{self.item_id}/replace/",
            {"new_listing_id": str(new_listing.id)},
            format="json",
        )
        self.assertEqual(resp.status_code, 404)

    def test_outfit_items_other_than_replaced_preserved(self):
        source2 = make_source()
        listing2 = make_listing(source2)
        self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(listing2.id)},
            format="json",
        )
        new_listing = make_listing(self.source)
        resp = self.client.patch(
            f"/api/v1/outfit/{self.outfit_id}/items/{self.item_id}/replace/",
            {"new_listing_id": str(new_listing.id)},
            format="json",
        )
        self.assertEqual(resp.status_code, 200)
        ids = [i["listing"]["id"] for i in resp.json()["items"]]
        self.assertIn(str(listing2.id), ids)
        self.assertIn(str(new_listing.id), ids)
        self.assertNotIn(str(self.listing.id), ids)


class OutfitMissingFieldsTest(TestCase):
    """AC-05.5 / AC-06.6: listings with missing data show truthfully."""

    def setUp(self):
        self.user = make_user()
        self.client = authed_client(self.user)
        source = make_source()
        # Listing with no name, no price — truthful missing_fields
        self.listing = Listing.objects.create(
            source=source,
            canonical_url=f"https://{source.domain}/partial/{uuid.uuid4().hex}",
            image_url=f"https://{source.domain}/img.jpg",
        )
        resp = self.client.post("/api/v1/outfit/", {}, format="json")
        self.outfit_id = resp.json()["id"]

    def test_missing_field_listing_included_truthfully(self):
        resp = self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(self.listing.id)},
            format="json",
        )
        self.assertEqual(resp.status_code, 201)
        item_listing = resp.json()["items"][0]["listing"]
        self.assertIsNone(item_listing["name"])
        self.assertIsNone(item_listing["price"])
        self.assertIn("name", item_listing["missing_fields"])


class OutfitEligibilityAndDeletionTest(TestCase):
    def setUp(self):
        self.user = make_user()
        self.client = authed_client(self.user)
        self.approved_source = make_source()
        self.outfit_id = self.client.post("/api/v1/outfit/", {}, format="json").json()["id"]

    def test_candidate_source_rejected_even_if_extraction_enabled(self):
        candidate_source = make_source(
            access_status=RetailerSource.AccessStatus.CANDIDATE,
            extraction_enabled=True,
        )
        listing = make_listing(candidate_source, name="Cotton Kurta")
        resp = self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(listing.id)},
            format="json",
        )
        self.assertEqual(resp.status_code, 400)

    def test_non_clothing_out_of_scope_item_rejected_on_add_and_replace(self):
        shoes = make_listing(self.approved_source, name="Leather Running Shoes")
        add_resp = self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(shoes.id)},
            format="json",
        )
        self.assertEqual(add_resp.status_code, 400)

        kurta = make_listing(self.approved_source, name="Linen Kurta")
        ok_resp = self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(kurta.id)},
            format="json",
        )
        item_id = ok_resp.json()["items"][0]["id"]

        handbag = make_listing(self.approved_source, name="Designer Handbag")
        replace_resp = self.client.patch(
            f"/api/v1/outfit/{self.outfit_id}/items/{item_id}/replace/",
            {"new_listing_id": str(handbag.id)},
            format="json",
        )
        self.assertEqual(replace_resp.status_code, 400)

    def test_account_deletion_cascades_outfits_preserving_other_users_and_listings(self):
        from apps.outfit.models import Outfit, OutfitItem

        kurta = make_listing(self.approved_source, name="Silk Kurta")
        self.client.post(
            f"/api/v1/outfit/{self.outfit_id}/items/",
            {"listing_id": str(kurta.id)},
            format="json",
        )
        other_user = make_user()
        other_client = authed_client(other_user)
        other_outfit_id = other_client.post("/api/v1/outfit/", {}, format="json").json()["id"]

        self.user.delete()

        self.assertFalse(Outfit.objects.filter(id=self.outfit_id).exists())
        self.assertFalse(OutfitItem.objects.filter(outfit_id=self.outfit_id).exists())
        self.assertTrue(Outfit.objects.filter(id=other_outfit_id).exists())
        self.assertTrue(Listing.objects.filter(id=kurta.id).exists())
