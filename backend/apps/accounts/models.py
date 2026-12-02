import uuid
import hashlib
import secrets

from django.contrib.auth.models import AbstractUser
from django.db import models
from django.db.models.functions import Lower
from django.utils import timezone

from .managers import UserManager


class User(AbstractUser):
    """Clothing Finder account identified by a canonical email address."""

    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    username = None
    email = models.EmailField(unique=True)
    email_verified_at = models.DateTimeField(null=True, blank=True)

    objects = UserManager()

    USERNAME_FIELD = "email"
    REQUIRED_FIELDS = []

    class Meta:
        constraints = [
            models.UniqueConstraint(
                Lower("email"),
                name="accounts_user_email_ci_unique",
            ),
        ]

    @property
    def is_email_verified(self):
        return self.email_verified_at is not None


class GoogleIdentity(models.Model):
    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    user = models.OneToOneField(User, on_delete=models.CASCADE, related_name="google_identity")
    subject = models.CharField(max_length=255, unique=True)
    email = models.EmailField()
    created_at = models.DateTimeField(auto_now_add=True)


class EmailActionToken(models.Model):
    class Kind(models.TextChoices):
        VERIFY = "VERIFY", "Verify email"
        RESET = "RESET", "Reset password"

    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    user = models.ForeignKey(User, on_delete=models.CASCADE, related_name="email_action_tokens")
    kind = models.CharField(max_length=10, choices=Kind.choices)
    token_digest = models.CharField(max_length=64, unique=True)
    expires_at = models.DateTimeField()
    used_at = models.DateTimeField(null=True, blank=True)
    revoked_at = models.DateTimeField(null=True, blank=True)
    created_at = models.DateTimeField(auto_now_add=True)

    class Meta:
        indexes = [models.Index(fields=["user", "kind", "created_at"])]

    @staticmethod
    def digest(raw_token):
        return hashlib.sha256(raw_token.encode("utf-8")).hexdigest()

    @classmethod
    def issue(cls, user, kind, lifetime):
        raw_token = secrets.token_urlsafe(32)
        cls.objects.create(
            user=user,
            kind=kind,
            token_digest=cls.digest(raw_token),
            expires_at=timezone.now() + lifetime,
        )
        return raw_token

    @property
    def is_usable(self):
        return (
            self.used_at is None
            and self.revoked_at is None
            and self.expires_at > timezone.now()
        )


class AuthRequestAttempt(models.Model):
    class Kind(models.TextChoices):
        VERIFY = "VERIFY", "Verification resend"
        RESET = "RESET", "Password reset"

    kind = models.CharField(max_length=10, choices=Kind.choices)
    email_digest = models.CharField(max_length=64, db_index=True)
    ip_digest = models.CharField(max_length=64, blank=True, db_index=True)
    created_at = models.DateTimeField(auto_now_add=True, db_index=True)


class SizeProfile(models.Model):
    """User-maintained preferred clothing sizes (FR-18 / S-14).

    Owned by the authenticated user account and cascade-deleted on account
    deletion (S-07). Stores raw user-entered preferences for tops, bottoms,
    and one-piece clothing without automatic conversion or fit inference.
    """

    id = models.UUIDField(primary_key=True, default=uuid.uuid4, editable=False)
    user = models.OneToOneField(
        User,
        on_delete=models.CASCADE,
        related_name="size_profile",
    )
    tops_size = models.CharField(max_length=40, null=True, blank=True)
    bottoms_size = models.CharField(max_length=40, null=True, blank=True)
    one_piece_size = models.CharField(max_length=40, null=True, blank=True)
    created_at = models.DateTimeField(auto_now_add=True)
    updated_at = models.DateTimeField(auto_now=True)

    def __str__(self):
        return f"SizeProfile({self.user.email})"
