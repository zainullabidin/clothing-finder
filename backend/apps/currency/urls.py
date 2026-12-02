from django.urls import path

from .views import OutfitBudgetEvaluationView

app_name = "currency"

urlpatterns = [
    path(
        "outfit/<uuid:outfit_pk>/budget/",
        OutfitBudgetEvaluationView.as_view(),
        name="outfit-budget",
    ),
]
