import uuid

from django.contrib.auth import authenticate, get_user_model
from django.db import IntegrityError, transaction
from django.test import TestCase
from django.urls import reverse
from django.utils import timezone


class UserDatabaseIntegrationTests(TestCase):
    password = "valid-test-password"

    def setUp(self):
        self.user_model = get_user_model()

    def test_user_creation_persists_uuid_and_hashed_password(self):
        user = self.user_model.objects.create_user(
            email="user@example.com",
            password=self.password,
        )

        persisted = self.user_model.objects.get(pk=user.pk)
        self.assertIsInstance(persisted.pk, uuid.UUID)
        self.assertNotEqual(persisted.password, self.password)
        self.assertTrue(persisted.check_password(self.password))

    def test_user_email_is_normalized_before_persistence(self):
        user = self.user_model.objects.create_user(
            email="  Mixed.Case@Example.COM  ",
            password=self.password,
        )

        persisted = self.user_model.objects.get(pk=user.pk)
        self.assertEqual(persisted.email, "mixed.case@example.com")

    def test_duplicate_canonical_email_is_rejected(self):
        self.user_model.objects.create_user(
            email="duplicate@example.com",
            password=self.password,
        )

        with self.assertRaises(IntegrityError), transaction.atomic():
            self.user_model.objects.create_user(
                email="duplicate@example.com",
                password=self.password,
            )

    def test_case_insensitive_duplicate_email_is_rejected(self):
        self.user_model.objects.create_user(
            email="test@example.com",
            password=self.password,
        )

        with self.assertRaises(IntegrityError), transaction.atomic():
            self.user_model.objects.create(
                email="Test@example.com",
                password="unusable-for-this-constraint-test",
            )

    def test_email_verification_timestamp_persists(self):
        verified_at = timezone.now()
        user = self.user_model.objects.create_user(
            email="verified@example.com",
            password=self.password,
            email_verified_at=verified_at,
        )

        persisted = self.user_model.objects.get(pk=user.pk)
        self.assertEqual(persisted.email_verified_at, verified_at)
        self.assertTrue(persisted.is_email_verified)

    def test_superuser_persists_required_flags(self):
        user = self.user_model.objects.create_superuser(
            email="ADMIN@EXAMPLE.COM",
            password=self.password,
        )

        persisted = self.user_model.objects.get(pk=user.pk)
        self.assertEqual(persisted.email, "admin@example.com")
        self.assertTrue(persisted.is_staff)
        self.assertTrue(persisted.is_superuser)
        self.assertTrue(persisted.is_active)

    def test_superuser_validation_rejects_false_required_flags(self):
        for flag in ("is_staff", "is_superuser"):
            with self.subTest(flag=flag), self.assertRaises(ValueError):
                self.user_model.objects.create_superuser(
                    email=f"{flag}@example.com",
                    password=self.password,
                    **{flag: False},
                )

    def test_django_authentication_and_admin_access_use_custom_user(self):
        user = self.user_model.objects.create_superuser(
            email="admin@example.com",
            password=self.password,
        )

        authenticated = authenticate(
            email=user.email,
            password=self.password,
        )
        self.assertEqual(authenticated, user)
        self.assertTrue(
            self.client.login(email=user.email, password=self.password)
        )
        response = self.client.get(reverse("admin:index"))
        self.assertEqual(response.status_code, 200)
