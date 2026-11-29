from django.urls import path
from rest_framework_simplejwt.views import TokenRefreshView

from .views import (
    DeleteAccountView, GoogleLinkView, GoogleSignInView, LoginView, LogoutView,
    MeView, PasswordRecoveryView, PasswordResetView, RegisterView,
    ResendVerificationView, SizeProfileView, VerifyEmailView,
)

urlpatterns = [
    path("auth/register/", RegisterView.as_view(), name="accounts-register"),
    path("auth/login/", LoginView.as_view(), name="accounts-login"),
    path("auth/token/refresh/", TokenRefreshView.as_view(), name="accounts-token-refresh"),
    path("auth/logout/", LogoutView.as_view(), name="accounts-logout"),
    path("auth/email/verify/", VerifyEmailView.as_view(), name="accounts-verify-email"),
    path("auth/email/resend/", ResendVerificationView.as_view(), name="accounts-resend-verification"),
    path("auth/password/recovery/", PasswordRecoveryView.as_view(), name="accounts-password-recovery"),
    path("auth/password/reset/", PasswordResetView.as_view(), name="accounts-password-reset"),
    path("auth/google/sign-in/", GoogleSignInView.as_view(), name="accounts-google-sign-in"),
    path("auth/google/link/", GoogleLinkView.as_view(), name="accounts-google-link"),
    path("auth/me/", MeView.as_view(), name="accounts-me"),
    path("auth/account/delete/", DeleteAccountView.as_view(), name="accounts-delete"),
    path("auth/size-profile/", SizeProfileView.as_view(), name="accounts-size-profile"),
]
