import base64

from django.conf import settings
from django.http import HttpResponse
from rest_framework import permissions, status, viewsets
from rest_framework.response import Response
from rest_framework.views import APIView

from .models import Listing, ListingReport
from .pagination import ListingPagination
from .serializers import (
    ComparisonRequestSerializer,
    ListingDetailSerializer,
    ListingReportCreateSerializer,
    ListingSerializer,
)
from .services.comparison import _is_listing_eligible, build_comparison_payload
from .services.freshness import attempt_refresh_async, needs_refresh
from .services.live_discovery import FIXTURE_SOURCE_DOMAIN


class ListingViewSet(viewsets.ReadOnlyModelViewSet):
    permission_classes = (permissions.AllowAny,)
    pagination_class = ListingPagination

    def get_queryset(self):
        queryset = Listing.objects.select_related("source").prefetch_related("purchase_routes", "facts")
        if not getattr(settings, "DEMO_FIXTURES_ENABLED", False):
            queryset = queryset.exclude(source__domain=FIXTURE_SOURCE_DOMAIN)
        return queryset

    def get_serializer_class(self):
        if self.action == "retrieve":
            return ListingDetailSerializer
        return ListingSerializer

    def retrieve(self, request, *args, **kwargs):
        """Return listing detail and trigger a background freshness refresh if eligible."""
        listing = self.get_object()
        serializer = self.get_serializer(listing)
        if needs_refresh(listing):
            attempt_refresh_async(listing)
        return Response(serializer.data)


class ListingComparisonView(APIView):
    """Guest-accessible temporary comparison of up to 3 eligible clothing items (FR-17 / S-13)."""

    permission_classes = (permissions.AllowAny,)

    def post(self, request):
        serializer = ComparisonRequestSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        payload = build_comparison_payload(serializer.validated_data["listing_ids"])
        return Response(payload, status=status.HTTP_200_OK)


class ListingReportView(APIView):
    """Authenticated inaccurate-listing report submission for review in Django Admin (FR-15 / S-16)."""

    permission_classes = (permissions.IsAuthenticated,)

    def post(self, request, listing_id):
        listing = (
            Listing.objects.select_related("source")
            .prefetch_related("purchase_routes", "facts")
            .filter(id=listing_id)
            .first()
        )
        if listing is None:
            return Response(
                {"detail": "Listing not found."},
                status=status.HTTP_404_NOT_FOUND,
            )
        if not _is_listing_eligible(listing):
            return Response(
                {
                    "detail": (
                        "Only eligible clothing listings can be reported; "
                        "shoes and accessories are not eligible."
                    )
                },
                status=status.HTTP_400_BAD_REQUEST,
            )
        serializer = ListingReportCreateSerializer(data=request.data)
        serializer.is_valid(raise_exception=True)
        report = ListingReport.objects.create(
            listing=listing,
            reporter=request.user,
            details=serializer.validated_data["details"],
        )
        return Response(
            {
                "id": str(report.id),
                "listing_id": str(listing.id),
                "listing_name": listing.name,
                "details": report.details,
                "created_at": report.created_at.isoformat(),
                "message": (
                    "Report submitted for review. "
                    "The original retailer remains responsible for correcting listing information."
                ),
            },
            status=status.HTTP_201_CREATED,
        )


def fixture_image(_request, _name):
    """Small local PNG used only by the deterministic S-02 demonstration fixtures."""
    png = base64.b64decode(
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII="
    )
    return HttpResponse(png, content_type="image/png")
