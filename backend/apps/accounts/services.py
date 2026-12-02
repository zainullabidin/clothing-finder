import hashlib
from datetime import timedelta

from django.conf import settings
from django.core.mail import send_mail
from django.db import transaction
from django.utils import timezone
from google.auth.transport import requests as google_requests
from google.oauth2 import id_token
from rest_framework.exceptions import AuthenticationFailed
from rest_framework_simplejwt.token_blacklist.models import BlacklistedToken, OutstandingToken

from .models import AuthRequestAttempt, EmailActionToken


GENERIC_VERIFICATION_RESPONSE = {"detail": "If the account is eligible, verification instructions will be sent."}
GENERIC_RECOVERY_RESPONSE = {"detail": "If the account exists, password reset instructions will be sent."}


def identity_digest(value):
    return hashlib.sha256(value.strip().lower().encode("utf-8")).hexdigest()


def record_attempt(kind, email, ip=""):
    return AuthRequestAttempt.objects.create(
        kind=kind,
        email_digest=identity_digest(email),
        ip_digest=identity_digest(ip) if ip else "",
    )


def under_limit(kind, email, *, email_limit, cooldown_seconds=0, ip="", ip_limit=None):
    now = timezone.now()
    email_digest = identity_digest(email)
    recent = AuthRequestAttempt.objects.filter(
        kind=kind,
        email_digest=email_digest,
        created_at__gte=now - timedelta(hours=1),
    )
    if recent.count() >= email_limit:
        return False
    if cooldown_seconds and recent.filter(created_at__gt=now - timedelta(seconds=cooldown_seconds)).exists():
        return False
    if ip and ip_limit is not None:
        if AuthRequestAttempt.objects.filter(
            kind=kind,
            ip_digest=identity_digest(ip),
            created_at__gte=now - timedelta(hours=1),
        ).count() >= ip_limit:
            return False
    return True


def issue_email_token(user, kind, lifetime, subject):
    if kind == EmailActionToken.Kind.RESET:
        EmailActionToken.objects.filter(
            user=user,
            kind=kind,
            used_at__isnull=True,
            revoked_at__isnull=True,
        ).update(revoked_at=timezone.now())
    raw_token = EmailActionToken.issue(user, kind, lifetime)
    send_mail(
        subject,
        f"Use this one-time Clothing Finder token: {raw_token}",
        settings.DEFAULT_FROM_EMAIL,
        [user.email],
        fail_silently=False,
    )
    return raw_token


@transaction.atomic
def consume_token(raw_token, kind):
    try:
        token = EmailActionToken.objects.select_for_update().select_related("user").get(
            token_digest=EmailActionToken.digest(raw_token),
            kind=kind,
        )
    except EmailActionToken.DoesNotExist as exc:
        raise ValueError("Invalid or expired token.") from exc
    if not token.is_usable:
        raise ValueError("Invalid or expired token.")
    token.used_at = timezone.now()
    token.save(update_fields=["used_at"])
    return token.user


def revoke_user_refresh_tokens(user):
    for outstanding in OutstandingToken.objects.filter(user=user):
        BlacklistedToken.objects.get_or_create(token=outstanding)


def verify_google_identity(raw_id_token):
    audience = settings.GOOGLE_OIDC_CLIENT_ID
    if not audience:
        raise AuthenticationFailed("Google sign-in is not configured.")
    try:
        claims = id_token.verify_oauth2_token(
            raw_id_token,
            google_requests.Request(),
            audience,
        )
    except ValueError as exc:
        raise AuthenticationFailed("Invalid Google identity token.") from exc
    if claims.get("iss") not in {"accounts.google.com", "https://accounts.google.com"}:
        raise AuthenticationFailed("Invalid Google token issuer.")
    if claims.get("email_verified") is not True:
        raise AuthenticationFailed("Google email is not verified.")
    if not claims.get("sub") or not claims.get("email"):
        raise AuthenticationFailed("Google identity is incomplete.")
    return claims
