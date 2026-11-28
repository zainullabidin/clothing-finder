"""
S-07 — Account Deletion backend tests.

Covers:
- Guest deletion denied (401).
- Authenticated deletion succeeds (204) and removes the user record.
- User isolation: deletion of one account does not affect another.
- Related data handling: Favourite rows cascade-deleted with the user.
- Deleted account cannot log in.
- Token / session invalidation: refresh token blacklisted on deletion.
- Repeated deletion: second DELETE with same (now-invalid) access token returns 401.
"""
from django.contrib.auth import get_user_model
from django.urls import reverse
from django.utils import timezone
from rest_framework.test import APITestCase
from rest_framework_simplejwt.token_blacklist.models import BlacklistedToken

from apps.accounts.models import EmailActionToken, GoogleIdentity


class AccountDeletionTests(APITestCase):
    password = "Strong-test-password-47"

    def create_user(self, email="user@example.com", verified=True):
        return get_user_model().objects.create_user(
            email=email,
            password=self.password,
            email_verified_at=timezone.now() if verified else None,
        )

    def login(self, email, password=None):
        response = self.client.post(
            reverse("accounts-login"),
            {"email": email, "password": password or self.password},
        )
        self.assertEqual(response.status_code, 200, response.data)
        return response.data

    # ------------------------------------------------------------------
    # 1. Guest deletion denied
    # ------------------------------------------------------------------
    def test_unauthenticated_delete_is_denied(self):
        response = self.client.delete(reverse("accounts-delete"))
        self.assertEqual(response.status_code, 401)

    # ------------------------------------------------------------------
    # 2. Authenticated deletion succeeds
    # ------------------------------------------------------------------
    def test_authenticated_deletion_removes_account_and_returns_204(self):
        user = self.create_user()
        tokens = self.login(user.email)
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {tokens['access']}")

        response = self.client.delete(reverse("accounts-delete"))

        self.assertEqual(response.status_code, 204)
        self.assertEqual(response.content, b"")
        self.assertFalse(get_user_model().objects.filter(email=user.email).exists())

    # ------------------------------------------------------------------
    # 3. User isolation
    # ------------------------------------------------------------------
    def test_deletion_does_not_affect_other_accounts(self):
        target = self.create_user(email="target@example.com")
        bystander = self.create_user(email="bystander@example.com")
        tokens = self.login(target.email)
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {tokens['access']}")

        self.client.delete(reverse("accounts-delete"))

        # bystander account must be intact
        self.assertTrue(get_user_model().objects.filter(email=bystander.email).exists())

    # ------------------------------------------------------------------
    # 4. Related data handling
    # ------------------------------------------------------------------
    def test_deletion_cascades_to_owned_related_records(self):
        """
        EmailActionToken, GoogleIdentity, and Favourite rows owned by the user
        must be removed via ON DELETE CASCADE when the user row is deleted,
        while unrelated users' records and catalog listings are preserved.
        """
        from datetime import timedelta
        from apps.catalog.models import Listing, RetailerSource
        from apps.wardrobe.models import Favourite

        user = self.create_user()
        other = self.create_user(email="other-fav@example.com")
        source = RetailerSource.objects.create(
            name="Fixture Retailer",
            domain="fixture.example.pk",
            access_status=RetailerSource.AccessStatus.APPROVED,
            extraction_enabled=True,
        )
        listing = Listing.objects.create(
            source=source,
            canonical_url="https://fixture.example.pk/products/deletion-test",
            name="Deletion Test Kurta",
            image_url="https://images.example.pk/kurta.jpg",
            price_amount="2499.00",
            currency="PKR",
            stock_status=Listing.StockStatus.IN_STOCK,
        )
        Favourite.objects.create(user=user, listing=listing)
        Favourite.objects.create(user=other, listing=listing)
        EmailActionToken.issue(user, EmailActionToken.Kind.VERIFY, timedelta(hours=1))
        GoogleIdentity.objects.create(user=user, subject="google-sub-del", email=user.email)

        tokens = self.login(user.email)
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {tokens['access']}")
        self.client.delete(reverse("accounts-delete"))

        # Cascade: tokens, identity, and user's favourites removed
        self.assertFalse(EmailActionToken.objects.filter(user_id=user.id).exists())
        self.assertFalse(GoogleIdentity.objects.filter(subject="google-sub-del").exists())
        self.assertFalse(Favourite.objects.filter(user_id=user.id).exists())
        # Unrelated user's favourite and catalog listing are preserved
        self.assertTrue(Favourite.objects.filter(user=other, listing=listing).exists())
        self.assertTrue(Listing.objects.filter(id=listing.id).exists())

    # ------------------------------------------------------------------
    # 5. Deleted account cannot log in
    # ------------------------------------------------------------------
    def test_deleted_account_cannot_authenticate(self):
        user = self.create_user()
        tokens = self.login(user.email)
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {tokens['access']}")
        self.client.delete(reverse("accounts-delete"))
        self.client.credentials()  # clear

        login_attempt = self.client.post(
            reverse("accounts-login"),
            {"email": user.email, "password": self.password},
        )
        # User no longer exists → LoginSerializer rejects credentials (400)
        self.assertIn(login_attempt.status_code, (400, 401))
        self.assertNotIn("access", login_attempt.data)
        self.assertNotIn("refresh", login_attempt.data)

    # ------------------------------------------------------------------
    # 6. Token / session invalidation
    # ------------------------------------------------------------------
    def test_deletion_blacklists_outstanding_refresh_tokens(self):
        user = self.create_user()
        tokens = self.login(user.email)
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {tokens['access']}")
        self.client.delete(reverse("accounts-delete"))

        # Attempting to refresh with the now-blacklisted token must fail
        refresh_attempt = self.client.post(
            reverse("accounts-token-refresh"),
            {"refresh": tokens["refresh"]},
        )
        self.assertEqual(refresh_attempt.status_code, 401)
        # BlacklistedToken row confirms revocation persisted
        self.assertGreaterEqual(BlacklistedToken.objects.count(), 1)

    # ------------------------------------------------------------------
    # 7. Repeated deletion
    # ------------------------------------------------------------------
    def test_repeated_delete_with_stale_access_token_returns_401(self):
        """
        After the first DELETE the user row is gone.  The access token is a
        self-contained JWT; SimpleJWT re-fetches the user on each protected
        request so a second DELETE with the same access token must return 401.
        """
        user = self.create_user()
        tokens = self.login(user.email)
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {tokens['access']}")

        first = self.client.delete(reverse("accounts-delete"))
        second = self.client.delete(reverse("accounts-delete"))

        self.assertEqual(first.status_code, 204)
        self.assertEqual(second.status_code, 401)
