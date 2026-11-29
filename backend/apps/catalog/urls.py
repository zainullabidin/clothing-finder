from django.urls import path
from rest_framework.routers import DefaultRouter

from .views import ListingComparisonView, ListingReportView, ListingViewSet, fixture_image


app_name = "catalog"
router = DefaultRouter()
router.register("listings", ListingViewSet, basename="listing")
urlpatterns = [
    path("listings/compare/", ListingComparisonView.as_view(), name="listing-compare"),
    path("listings/<uuid:listing_id>/report/", ListingReportView.as_view(), name="listing-report"),
    path("fixture-images/<slug:_name>.png", fixture_image, name="fixture-image"),
] + router.urls
