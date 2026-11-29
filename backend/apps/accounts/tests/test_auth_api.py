from datetime import timedelta
from unittest.mock import patch

from django.contrib.auth import get_user_model
from django.core import mail
from django.test import override_settings
from django.urls import reverse
from django.utils import timezone
from rest_framework.test import APITestCase
from rest_framework_simplejwt.token_blacklist.models import BlacklistedToken

from apps.accounts.models import EmailActionToken, GoogleIdentity


@override_settings(EMAIL_BACKEND="django.core.mail.backends.locmem.EmailBackend")
class AuthenticationApiTests(APITestCase):
    password = "Strong-test-password-47"

    def create_user(self, email="user@example.com", verified=True):
        return get_user_model().objects.create_user(
            email=email,
            password=self.password,
            email_verified_at=timezone.now() if verified else None,
        )

    def test_registration_is_unverified_and_sends_verification_email(self):
        response = self.client.post(
            reverse("accounts-register"),
            {"email": " New.User@Example.COM ", "password": self.password},
        )

        self.assertEqual(response.status_code, 202)
        user = get_user_model().objects.get(email="new.user@example.com")
        self.assertFalse(user.is_email_verified)
        self.assertEqual(len(mail.outbox), 1)
        self.assertEqual(
            EmailActionToken.objects.filter(user=user, kind="VERIFY").count(), 1
        )
        duplicate = self.client.post(
            reverse("accounts-register"),
            {"email": "new.user@example.com", "password": self.password},
        )
        self.assertEqual(duplicate.status_code, 202)
        self.assertEqual(response.data, duplicate.data)
        self.assertNotIn("password", response.data)

    def test_login_requires_verified_email_and_returns_jwt_when_verified(self):
        self.create_user(verified=False)
        denied = self.client.post(
            reverse("accounts-login"),
            {"email": "USER@EXAMPLE.COM", "password": self.password},
        )
        self.assertEqual(denied.status_code, 403)

        user = get_user_model().objects.get()
        user.email_verified_at = timezone.now()
        user.save(update_fields=["email_verified_at"])
        allowed = self.client.post(
            reverse("accounts-login"),
            {"email": "USER@EXAMPLE.COM", "password": self.password},
        )
        self.assertEqual(allowed.status_code, 200)
        self.assertIn("access", allowed.data)
        self.assertIn("refresh", allowed.data)
        self.assertEqual(allowed.data["user"]["id"], str(user.id))

    def test_email_verification_token_is_single_use(self):
        user = self.create_user(verified=False)
        raw = EmailActionToken.issue(user, EmailActionToken.Kind.VERIFY, timedelta(hours=24))

        first = self.client.post(reverse("accounts-verify-email"), {"token": raw})
        second = self.client.post(reverse("accounts-verify-email"), {"token": raw})

        self.assertEqual(first.status_code, 200)
        self.assertEqual(second.status_code, 400)
        user.refresh_from_db()
        self.assertTrue(user.is_email_verified)

    def test_expired_email_verification_token_is_rejected(self):
        user = self.create_user(verified=False)
        raw = EmailActionToken.issue(user, EmailActionToken.Kind.VERIFY, timedelta(seconds=-1))
        response = self.client.post(reverse("accounts-verify-email"), {"token": raw})
        self.assertEqual(response.status_code, 400)
        user.refresh_from_db()
        self.assertFalse(user.is_email_verified)

    def test_resend_is_enumeration_resistant_and_obeys_cooldown(self):
        self.create_user(verified=False)
        known = self.client.post(reverse("accounts-resend-verification"), {"email": "user@example.com"})
        unknown = self.client.post(reverse("accounts-resend-verification"), {"email": "missing@example.com"})
        repeated = self.client.post(reverse("accounts-resend-verification"), {"email": "user@example.com"})

        self.assertEqual(known.status_code, 202)
        self.assertEqual(unknown.status_code, 202)
        self.assertEqual(repeated.status_code, 202)
        self.assertEqual(known.data, unknown.data)
        self.assertEqual(len(mail.outbox), 1)

    def test_password_recovery_is_enumeration_resistant_and_replacement_revokes_old_token(self):
        user = self.create_user()
        known = self.client.post(reverse("accounts-password-recovery"), {"email": user.email})
        first = EmailActionToken.objects.get(user=user, kind="RESET")
        unknown = self.client.post(reverse("accounts-password-recovery"), {"email": "missing@example.com"})
        first.created_at = timezone.now() - timedelta(minutes=2)
        first.save(update_fields=["created_at"])
        self.client.post(reverse("accounts-password-recovery"), {"email": user.email})

        self.assertEqual(known.status_code, 202)
        self.assertEqual(unknown.status_code, 202)
        self.assertEqual(known.data, unknown.data)
        first.refresh_from_db()
        self.assertIsNotNone(first.revoked_at)

    def test_password_reset_is_single_use_and_revokes_refresh_tokens(self):
        user = self.create_user()
        login = self.client.post(reverse("accounts-login"), {"email": user.email, "password": self.password})
        raw = EmailActionToken.issue(user, EmailActionToken.Kind.RESET, timedelta(hours=1))

        reset = self.client.post(
            reverse("accounts-password-reset"),
            {"token": raw, "new_password": "Different-strong-password-83"},
        )

        self.assertEqual(reset.status_code, 200)
        user.refresh_from_db()
        self.assertTrue(user.check_password("Different-strong-password-83"))
        self.assertGreaterEqual(BlacklistedToken.objects.filter(token__user=user).count(), 1)
        reused = self.client.post(
            reverse("accounts-password-reset"),
            {"token": raw, "new_password": "Another-strong-password-92"},
        )
        self.assertEqual(reused.status_code, 400)
        refresh = self.client.post(reverse("accounts-token-refresh"), {"refresh": login.data["refresh"]})
        self.assertEqual(refresh.status_code, 401)

    def test_full_password_reset_then_login_with_new_password_and_pasted_token_whitespace(self):
        user = self.create_user()
        initial_login = self.client.post(
            reverse("accounts-login"),
            {"email": user.email, "password": self.password},
        )
        self.assertEqual(initial_login.status_code, 200)

        recovery = self.client.post(reverse("accounts-password-recovery"), {"email": user.email})
        self.assertEqual(recovery.status_code, 202)
        reset_mail_body = mail.outbox[-1].body
        raw_token = reset_mail_body.split(": ", 1)[1].strip()

        new_password = "Updated-Strong-Password-99!"
        # Simulate token pasted from email with leading/trailing whitespace
        reset = self.client.post(
            reverse("accounts-password-reset"),
            {"token": f"  {raw_token}\n", "new_password": new_password},
        )
        self.assertEqual(reset.status_code, 200)

        new_login = self.client.post(
            reverse("accounts-login"),
            {"email": user.email, "password": new_password},
        )
        self.assertEqual(new_login.status_code, 200)
        self.assertIn("access", new_login.data)

        old_login = self.client.post(
            reverse("accounts-login"),
            {"email": user.email, "password": self.password},
        )
        self.assertEqual(old_login.status_code, 400)
        self.assertIn("Invalid email or password.", str(old_login.data))

        subsequent_reset = self.client.post(
            reverse("accounts-password-reset"),
            {"token": raw_token, "new_password": "Another-Strong-Password-77!"},
        )
        self.assertEqual(subsequent_reset.status_code, 400)
        self.assertEqual(subsequent_reset.data["detail"], "Invalid or expired token.")

    def test_logout_blacklists_submitted_refresh_token(self):
        user = self.create_user()
        login = self.client.post(reverse("accounts-login"), {"email": user.email, "password": self.password})
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {login.data['access']}")

        response = self.client.post(reverse("accounts-logout"), {"refresh": login.data["refresh"]})
        reused = self.client.post(reverse("accounts-token-refresh"), {"refresh": login.data["refresh"]})

        self.assertEqual(response.status_code, 204)
        self.assertEqual(reused.status_code, 401)

    def test_refresh_rotation_rejects_reuse_of_the_old_refresh(self):
        user = self.create_user()
        login = self.client.post(reverse("accounts-login"), {"email": user.email, "password": self.password})
        first = self.client.post(reverse("accounts-token-refresh"), {"refresh": login.data["refresh"]})
        reused = self.client.post(reverse("accounts-token-refresh"), {"refresh": login.data["refresh"]})
        self.assertEqual(first.status_code, 200)
        self.assertIn("refresh", first.data)
        self.assertEqual(reused.status_code, 401)

    @patch("apps.accounts.views.verify_google_identity")
    def test_google_sign_in_creates_new_account_but_never_auto_links_matching_email(self, verify):
        existing = self.create_user(email="existing@example.com")
        verify.return_value = {"sub": "google-new", "email": existing.email, "email_verified": True}
        collision = self.client.post(reverse("accounts-google-sign-in"), {"id_token": "token"})
        self.assertEqual(collision.status_code, 409)
        self.assertFalse(GoogleIdentity.objects.filter(user=existing).exists())

        verify.return_value = {"sub": "google-created", "email": "created@example.com", "email_verified": True}
        created = self.client.post(reverse("accounts-google-sign-in"), {"id_token": "token"})
        self.assertEqual(created.status_code, 200)
        google_user = get_user_model().objects.get(email="created@example.com")
        self.assertTrue(google_user.is_email_verified)
        self.assertTrue(GoogleIdentity.objects.filter(user=google_user, subject="google-created").exists())

    @patch("apps.accounts.views.verify_google_identity")
    def test_google_link_requires_authentication_and_preserves_account_isolation(self, verify):
        user = self.create_user(email="owner@example.com")
        other = self.create_user(email="other@example.com")
        GoogleIdentity.objects.create(user=other, subject="already-linked", email=other.email)
        verify.return_value = {"sub": "manual-sub", "email": "google@example.com", "email_verified": True}

        denied = self.client.post(reverse("accounts-google-link"), {"id_token": "token"})
        self.assertEqual(denied.status_code, 401)

        login = self.client.post(reverse("accounts-login"), {"email": user.email, "password": self.password})
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {login.data['access']}")
        linked = self.client.post(reverse("accounts-google-link"), {"id_token": "token"})
        self.assertEqual(linked.status_code, 201)
        self.assertTrue(GoogleIdentity.objects.filter(user=user, subject="manual-sub").exists())

        verify.return_value = {"sub": "already-linked", "email": other.email, "email_verified": True}
        conflict = self.client.post(reverse("accounts-google-link"), {"id_token": "token"})
        self.assertEqual(conflict.status_code, 409)
        self.assertFalse(GoogleIdentity.objects.filter(user=user, subject="already-linked").exists())

    def test_profile_requires_authentication_and_returns_only_current_user(self):
        first = self.create_user(email="first@example.com")
        self.create_user(email="second@example.com")
        self.assertEqual(self.client.get(reverse("accounts-me")).status_code, 401)
        login = self.client.post(reverse("accounts-login"), {"email": first.email, "password": self.password})
        self.client.credentials(HTTP_AUTHORIZATION=f"Bearer {login.data['access']}")
        response = self.client.get(reverse("accounts-me"))
        self.assertEqual(response.status_code, 200)
        self.assertEqual(response.data["email"], first.email)
