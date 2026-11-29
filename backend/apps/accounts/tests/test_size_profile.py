from django.contrib.auth import get_user_model
from django.urls import reverse
from django.utils import timezone
from rest_framework.test import APITestCase

from apps.accounts.models import SizeProfile

User = get_user_model()


class SizeProfileApiTests(APITestCase):
    def setUp(self):
        self.user_a = User.objects.create_user(
            email="a@example.com",
            password="Password123!",
            email_verified_at=timezone.now(),
        )
        self.user_b = User.objects.create_user(
            email="b@example.com",
            password="Password123!",
            email_verified_at=timezone.now(),
        )
        self.url = reverse("accounts-size-profile")

    def _auth(self, email):
        res = self.client.post(
            reverse("accounts-login"),
            {"email": email, "password": "Password123!"},
            format="json",
        )
        self.assertEqual(res.status_code, 200)
        return {"HTTP_AUTHORIZATION": f"Bearer {res.data['access']}"}

    def test_unauthenticated_requests_are_rejected(self):
        self.assertEqual(self.client.get(self.url).status_code, 401)
        self.assertEqual(
            self.client.patch(self.url, {"tops_size": "M"}, format="json").status_code,
            401,
        )

    def test_get_missing_profile_returns_empty_without_inventing_defaults(self):
        headers = self._auth("a@example.com")
        res = self.client.get(self.url, **headers)
        self.assertEqual(res.status_code, 200)
        self.assertIsNone(res.data["tops_size"])
        self.assertIsNone(res.data["bottoms_size"])
        self.assertIsNone(res.data["one_piece_size"])
        self.assertIsNone(res.data["updated_at"])

    def test_independent_category_updates_preserve_other_categories(self):
        headers = self._auth("a@example.com")

        res1 = self.client.patch(self.url, {"tops_size": "M"}, format="json", **headers)
        self.assertEqual(res1.status_code, 200)
        self.assertEqual(res1.data["tops_size"], "M")
        self.assertIsNone(res1.data["bottoms_size"])
        self.assertIsNone(res1.data["one_piece_size"])

        res2 = self.client.patch(
            self.url, {"bottoms_size": "32"}, format="json", **headers
        )
        self.assertEqual(res2.status_code, 200)
        self.assertEqual(res2.data["tops_size"], "M")
        self.assertEqual(res2.data["bottoms_size"], "32")
        self.assertIsNone(res2.data["one_piece_size"])

        res3 = self.client.patch(
            self.url, {"one_piece_size": "Medium"}, format="json", **headers
        )
        self.assertEqual(res3.status_code, 200)
        self.assertEqual(res3.data["tops_size"], "M")
        self.assertEqual(res3.data["bottoms_size"], "32")
        self.assertEqual(res3.data["one_piece_size"], "Medium")

        # Updating tops_size later must not overwrite bottoms_size or one_piece_size
        res4 = self.client.patch(self.url, {"tops_size": "L"}, format="json", **headers)
        self.assertEqual(res4.status_code, 200)
        self.assertEqual(res4.data["tops_size"], "L")
        self.assertEqual(res4.data["bottoms_size"], "32")
        self.assertEqual(res4.data["one_piece_size"], "Medium")

        # Blank string clears only that category
        res5 = self.client.patch(self.url, {"bottoms_size": "  "}, format="json", **headers)
        self.assertEqual(res5.status_code, 200)
        self.assertEqual(res5.data["tops_size"], "L")
        self.assertIsNone(res5.data["bottoms_size"])
        self.assertEqual(res5.data["one_piece_size"], "Medium")

    def test_user_isolation_and_validation(self):
        headers_a = self._auth("a@example.com")
        headers_b = self._auth("b@example.com")

        self.client.patch(self.url, {"tops_size": "S"}, format="json", **headers_a)
        res_b = self.client.get(self.url, **headers_b)
        self.assertEqual(res_b.status_code, 200)
        self.assertIsNone(res_b.data["tops_size"])

        too_long = self.client.patch(
            self.url, {"tops_size": "X" * 41}, format="json", **headers_a
        )
        self.assertEqual(too_long.status_code, 400)

    def test_account_deletion_cascades_to_size_profile(self):
        headers = self._auth("a@example.com")
        self.client.patch(
            self.url,
            {"tops_size": "M", "bottoms_size": "32", "one_piece_size": "L"},
            format="json",
            **headers,
        )
        self.assertEqual(SizeProfile.objects.filter(user=self.user_a).count(), 1)

        delete_res = self.client.delete(reverse("accounts-delete"), **headers)
        self.assertEqual(delete_res.status_code, 204)
        self.assertEqual(SizeProfile.objects.filter(user_id=self.user_a.id).count(), 0)
