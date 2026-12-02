from django.urls import path

from .views import ClothingSearchView, ColourGuidanceView, SearchOptionsView

app_name = "discovery"

urlpatterns = [
    path("search/options/", SearchOptionsView.as_view(), name="search-options"),
    path("search/", ClothingSearchView.as_view(), name="search"),
    path("guidance/colour/", ColourGuidanceView.as_view(), name="colour-guidance"),
]
