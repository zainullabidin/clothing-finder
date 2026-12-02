from datetime import timedelta

from django.contrib.auth import get_user_model
from django.db import transaction
from django.utils import timezone
from rest_framework import status
from rest_framework.exceptions import AuthenticationFailed
from rest_framework.permissions import AllowAny, IsAuthenticated
from rest_framework.response import Response
from rest_framework.views import APIView
from rest_framework_simplejwt.tokens import RefreshToken, TokenError

from .models import AuthRequestAttempt, EmailActionToken, GoogleIdentity
from .serializers import (
    EmailSerializer, GoogleTokenSerializer, LoginSerializer, RefreshSerializer,
    RegistrationSerializer, ResetSerializer, TokenSerializer, UserSerializer,
)
from .services import (
    GENERIC_RECOVERY_RESPONSE, GENERIC_VERIFICATION_RESPONSE, consume_token,
    issue_email_token, record_attempt, revoke_user_refresh_tokens, under_limit,
    verify_google_identity,
)


def token_response(user):
    if not user.is_active:
        raise AuthenticationFailed("Account is inactive.")
    refresh = RefreshToken.for_user(user)
    return {"access": str(refresh.access_token), "refresh": str(refresh), "user": UserSerializer(user).data}


class RegisterView(APIView):
    permission_classes = [AllowAny]

    def post(self, request):
        serializer = RegistrationSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        email = serializer.validated_data["email"]
        if not get_user_model().objects.filter(email__iexact=email).exists():
            user = serializer.save()
            issue_email_token(user, EmailActionToken.Kind.VERIFY, timedelta(hours=24), "Verify your Clothing Finder email")
        return Response(GENERIC_VERIFICATION_RESPONSE, status=status.HTTP_202_ACCEPTED)


class LoginView(APIView):
    permission_classes = [AllowAny]

    def post(self, request):
        serializer = LoginSerializer(data=request.data, context={"request": request})
        serializer.is_valid(raise_exception=True)
        user = serializer.validated_data["user"]
        if not user.is_email_verified:
            return Response({"detail": "Email verification is required."}, status=status.HTTP_403_FORBIDDEN)
        return Response(token_response(user))


class VerifyEmailView(APIView):
    permission_classes = [AllowAny]

    def post(self, request):
        serializer = TokenSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        try:
            user = consume_token(serializer.validated_data["token"], EmailActionToken.Kind.VERIFY)
        except ValueError as exc:
            return Response({"detail": str(exc)}, status=status.HTTP_400_BAD_REQUEST)
        if not user.is_email_verified:
            user.email_verified_at = timezone.now()
            user.save(update_fields=["email_verified_at"])
        return Response({"detail": "Email verified."})


class ResendVerificationView(APIView):
    permission_classes = [AllowAny]

    def post(self, request):
        serializer = EmailSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        email = get_user_model().objects._canonical_email(serializer.validated_data["email"])
        if under_limit(AuthRequestAttempt.Kind.VERIFY, email, email_limit=5, cooldown_seconds=60):
            record_attempt(AuthRequestAttempt.Kind.VERIFY, email)
            user = get_user_model().objects.filter(email__iexact=email, email_verified_at__isnull=True).first()
            if user:
                issue_email_token(user, EmailActionToken.Kind.VERIFY, timedelta(hours=24), "Verify your Clothing Finder email")
        return Response(GENERIC_VERIFICATION_RESPONSE, status=status.HTTP_202_ACCEPTED)


class PasswordRecoveryView(APIView):
    permission_classes = [AllowAny]

    def post(self, request):
        serializer = EmailSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        email = get_user_model().objects._canonical_email(serializer.validated_data["email"])
        ip = request.META.get("REMOTE_ADDR", "")
        if under_limit(AuthRequestAttempt.Kind.RESET, email, email_limit=5, ip=ip, ip_limit=20):
            record_attempt(AuthRequestAttempt.Kind.RESET, email, ip)
            user = get_user_model().objects.filter(email__iexact=email).first()
            if user:
                issue_email_token(user, EmailActionToken.Kind.RESET, timedelta(hours=1), "Reset your Clothing Finder password")
        return Response(GENERIC_RECOVERY_RESPONSE, status=status.HTTP_202_ACCEPTED)


class PasswordResetView(APIView):
    permission_classes = [AllowAny]

    @transaction.atomic
    def post(self, request):
        serializer = ResetSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        try:
            user = consume_token(serializer.validated_data["token"], EmailActionToken.Kind.RESET)
        except ValueError as exc:
            return Response({"detail": str(exc)}, status=status.HTTP_400_BAD_REQUEST)
        user.set_password(serializer.validated_data["new_password"])
        user.save(update_fields=["password"])
        EmailActionToken.objects.filter(user=user, kind=EmailActionToken.Kind.RESET, used_at__isnull=True).update(revoked_at=timezone.now())
        revoke_user_refresh_tokens(user)
        return Response({"detail": "Password reset completed."})


class LogoutView(APIView):
    permission_classes = [IsAuthenticated]

    def post(self, request):
        serializer = RefreshSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        try:
            token = RefreshToken(serializer.validated_data["refresh"])
            if str(token.get("user_id")) != str(request.user.id):
                raise TokenError("Refresh token does not belong to this account.")
            token.blacklist()
        except TokenError:
            return Response({"detail": "Invalid refresh token."}, status=status.HTTP_400_BAD_REQUEST)
        return Response(status=status.HTTP_204_NO_CONTENT)


class GoogleSignInView(APIView):
    permission_classes = [AllowAny]

    @transaction.atomic
    def post(self, request):
        serializer = GoogleTokenSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        claims = verify_google_identity(serializer.validated_data["id_token"])
        identity = GoogleIdentity.objects.select_related("user").filter(subject=claims["sub"]).first()
        if identity:
            return Response(token_response(identity.user))
        email = get_user_model().objects._canonical_email(claims["email"])
        if get_user_model().objects.filter(email__iexact=email).exists():
            return Response({"detail": "Sign in to the existing account and link Google in Account Settings."}, status=status.HTTP_409_CONFLICT)
        user = get_user_model().objects.create_user(email=email, password=None, email_verified_at=timezone.now())
        user.set_unusable_password()
        user.save(update_fields=["password"])
        GoogleIdentity.objects.create(user=user, subject=claims["sub"], email=email)
        return Response(token_response(user))


class GoogleLinkView(APIView):
    permission_classes = [IsAuthenticated]

    def post(self, request):
        serializer = GoogleTokenSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        claims = verify_google_identity(serializer.validated_data["id_token"])
        if GoogleIdentity.objects.filter(subject=claims["sub"]).exists() or GoogleIdentity.objects.filter(user=request.user).exists():
            return Response({"detail": "Google identity or account is already linked."}, status=status.HTTP_409_CONFLICT)
        GoogleIdentity.objects.create(user=request.user, subject=claims["sub"], email=claims["email"].lower())
        return Response(UserSerializer(request.user).data, status=status.HTTP_201_CREATED)


class MeView(APIView):
    permission_classes = [IsAuthenticated]

    def get(self, request):
        return Response(UserSerializer(request.user).data)


class DeleteAccountView(APIView):
    """
    Authenticated account deletion.

    Deletes the authenticated user's account and all owned records within a
    single atomic transaction, then revokes all outstanding JWT refresh tokens
    so that any client holding credentials cannot refresh into a new access
    token.  Returns 204 on success.

    S-08 coordination note: S-08 must check whether the account still exists
    before replaying any pending synchronisation operation.  Deletion is
    authoritative; a 404 on the pending-sync user is the signal to discard
    the operation rather than recreating the account record.  No pending-sync
    queue is built here.
    """

    permission_classes = [IsAuthenticated]

    @transaction.atomic
    def delete(self, request):
        user = request.user
        # Revoke all outstanding refresh tokens first so that any in-flight
        # client token-refresh call fails immediately after the account row is
        # deleted.  revoke_user_refresh_tokens uses get_or_create so it is
        # idempotent and safe to call even if tokens were already blacklisted.
        revoke_user_refresh_tokens(user)
        # Cascade deletes owned records (Favourite rows via wardrobe.Favourite
        # FK ON DELETE CASCADE, EmailActionToken rows, GoogleIdentity row).
        # AuthRequestAttempt rows are keyed by hashed email, not FK – they are
        # intentionally left; they carry no personal data beyond the digest.
        user.delete()
        return Response(status=status.HTTP_204_NO_CONTENT)


class SizeProfileView(APIView):
    """Authenticated user-owned personal size profile (FR-18 / S-14)."""

    permission_classes = [IsAuthenticated]

    def get(self, request):
        from .models import SizeProfile
        from .serializers import SizeProfileSerializer

        profile = SizeProfile.objects.filter(user=request.user).first()
        if profile is None:
            return Response(
                {
                    "tops_size": None,
                    "bottoms_size": None,
                    "one_piece_size": None,
                    "updated_at": None,
                },
                status=status.HTTP_200_OK,
            )
        return Response(SizeProfileSerializer(profile).data, status=status.HTTP_200_OK)

    def patch(self, request):
        from .models import SizeProfile
        from .serializers import SizeProfileSerializer

        profile, _ = SizeProfile.objects.get_or_create(user=request.user)
        serializer = SizeProfileSerializer(profile, data=request.data, partial=True)
        serializer.is_valid(raise_exception=True)
        serializer.save()
        return Response(serializer.data, status=status.HTTP_200_OK)

    def put(self, request):
        from .models import SizeProfile
        from .serializers import SizeProfileSerializer

        profile, _ = SizeProfile.objects.get_or_create(user=request.user)
        serializer = SizeProfileSerializer(profile, data=request.data, partial=True)
        serializer.is_valid(raise_exception=True)
        serializer.save()
        return Response(serializer.data, status=status.HTTP_200_OK)
