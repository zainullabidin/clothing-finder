from importlib import import_module
from unittest.mock import patch

from django.test import SimpleTestCase


class UserManagerTests(SimpleTestCase):
    def _load_foundation(self):
        try:
            managers = import_module("apps.accounts.managers")
            models = import_module("apps.accounts.models")
        except ModuleNotFoundError as exc:
            self.fail(
                "S-04 Foundation custom user manager/model is not implemented: "
                f"{exc.name}"
            )
        return managers.UserManager, models.User

    def _manager(self):
        manager_class, user_class = self._load_foundation()
        manager = manager_class()
        manager.model = user_class
        return manager, user_class

    def test_user_uses_the_custom_user_manager(self):
        manager_class, user_class = self._load_foundation()

        self.assertIsInstance(user_class._default_manager, manager_class)

    def test_create_user_requires_an_email(self):
        manager, _ = self._manager()

        with self.assertRaises(ValueError):
            manager.create_user(email="", password="valid-test-password")

    def test_create_user_canonicalizes_the_complete_email(self):
        manager, user_class = self._manager()

        with patch.object(user_class, "save", autospec=True) as save:
            user = manager.create_user(
                email="  Mixed.Case@Example.COM  ",
                password="valid-test-password",
            )

        self.assertEqual(user.email, "mixed.case@example.com")
        self.assertTrue(user.check_password("valid-test-password"))
        save.assert_called_once()

    def test_create_superuser_sets_required_flags(self):
        manager, user_class = self._manager()

        with patch.object(user_class, "save", autospec=True):
            user = manager.create_superuser(
                email="ADMIN@EXAMPLE.COM",
                password="valid-test-password",
            )

        self.assertEqual(user.email, "admin@example.com")
        self.assertTrue(user.is_staff)
        self.assertTrue(user.is_superuser)
        self.assertTrue(user.is_active)

    def test_create_superuser_rejects_false_required_flags(self):
        manager, _ = self._manager()

        for flag in ("is_staff", "is_superuser"):
            with self.subTest(flag=flag), self.assertRaises(ValueError):
                manager.create_superuser(
                    email="admin@example.com",
                    password="valid-test-password",
                    **{flag: False},
                )
