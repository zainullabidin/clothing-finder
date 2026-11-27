from django.urls import path

from .views import FavouriteDetailView, FavouriteListCreateView

app_name = "wardrobe"

urlpatterns = [
    path("favourites/", FavouriteListCreateView.as_view(), name="favourite-list"),
    path("favourites/<uuid:pk>/", FavouriteDetailView.as_view(), name="favourite-detail"),
]
