from django.urls import path

from .views import (
    OutfitDetailView,
    OutfitItemAddView,
    OutfitItemRemoveView,
    OutfitItemReplaceView,
    OutfitListCreateView,
)

app_name = "outfit"

urlpatterns = [
    path("outfit/", OutfitListCreateView.as_view(), name="list-create"),
    path("outfit/<uuid:pk>/", OutfitDetailView.as_view(), name="detail"),
    path("outfit/<uuid:outfit_pk>/items/", OutfitItemAddView.as_view(), name="item-add"),
    path("outfit/<uuid:outfit_pk>/items/<uuid:item_pk>/", OutfitItemRemoveView.as_view(), name="item-remove"),
    path("outfit/<uuid:outfit_pk>/items/<uuid:item_pk>/replace/", OutfitItemReplaceView.as_view(), name="item-replace"),
]
