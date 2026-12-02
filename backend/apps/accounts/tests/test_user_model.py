from datetime import datetime, timezone as datetime_timezone
from importlib import import_module

from django.core.exceptions import FieldDoesNotExist
from django.db.models import NOT_PROVIDED, UniqueConstraint
from django.db.models.functions import Lower
from django.test import SimpleTestCase


class UserModelTests(SimpleTestCase):
    def _user_class(self):
        try:
            models = import_module("apps.accounts.models")
        except ModuleNotFoundError as exc:
            self.fail(
                "S-04 Foundation custom user model is not implemented: "
                f"{exc.name}"
            )
        return models.User

    def test_email_is_the_unique_login_identity(self):
        user_class = self._user_class()
        email_field = user_class._meta.get_field("email")

        self.assertEqual(user_class.USERNAME_FIELD, "email")
        self.assertEqual(user_class.REQUIRED_FIELDS, [])
        self.assertTrue(email_field.unique)
        with self.assertRaises(FieldDoesNotExist):
            user_class._meta.get_field("username")

    def test_email_has_case_insensitive_database_constraint(self):
        user_class = self._user_class()
        constraints = [
            constraint
            for constraint in user_class._meta.constraints
            if isinstance(constraint, UniqueConstraint)
            and constraint.name == "accounts_user_email_ci_unique"
        ]

        self.assertEqual(len(constraints), 1)
        self.assertEqual(len(constraints[0].expressions), 1)
        self.assertIsInstance(constraints[0].expressions[0], Lower)
        self.assertEqual(
            constraints[0].expressions[0].get_source_expressions()[0].name,
            "email",
        )

    def test_password_is_hashed_by_django(self):
        user_class = self._user_class()
        user = user_class(email="user@example.com")

        user.set_password("valid-test-password")

        self.assertNotEqual(user.password, "valid-test-password")
        self.assertTrue(user.check_password("valid-test-password"))

    def test_new_user_is_unverified_by_default(self):
        user_class = self._user_class()
        field = user_class._meta.get_field("email_verified_at")
        user = user_class(email="user@example.com")

        self.assertTrue(field.null)
        self.assertIn(field.default, (None, NOT_PROVIDED))
        self.assertIsNone(user.email_verified_at)
        self.assertFalse(user.is_email_verified)

    def test_verification_state_comes_from_the_timestamp(self):
        user_class = self._user_class()
        user = user_class(
            email="user@example.com",
            email_verified_at=datetime(2026, 11, 26, tzinfo=datetime_timezone.utc),
        )

        self.assertTrue(user.is_email_verified)
