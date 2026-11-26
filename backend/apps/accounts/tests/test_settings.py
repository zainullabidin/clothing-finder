from django.conf import settings
from django.test import SimpleTestCase


class CustomUserSettingsTests(SimpleTestCase):
    def test_accounts_app_is_installed(self):
        self.assertIn(
            "apps.accounts",
            settings.INSTALLED_APPS,
            "S-04 Foundation requires the accounts app to be installed.",
        )

    def test_auth_user_model_uses_accounts_user(self):
        self.assertEqual(
            settings.AUTH_USER_MODEL,
            "accounts.User",
            "AC-09.14 requires the approved custom Django user model.",
        )
