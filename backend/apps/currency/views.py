from decimal import Decimal, InvalidOperation

from django.shortcuts import get_object_or_404
from rest_framework import permissions, status
from rest_framework.response import Response
from rest_framework.views import APIView

from apps.outfit.models import Outfit

from .services import evaluate_outfit_budget


class OutfitBudgetEvaluationView(APIView):
    permission_classes = (permissions.IsAuthenticated,)

    def get(self, request, outfit_pk):
        outfit = get_object_or_404(
            Outfit.objects.prefetch_related("items", "items__listing"),
            pk=outfit_pk,
            user=request.user,
        )

        raw_budget = request.query_params.get("budget_pkr")
        budget_pkr: Decimal | None = None
        if raw_budget is not None and raw_budget.strip() != "":
            try:
                budget_pkr = Decimal(raw_budget.strip())
            except (InvalidOperation, ValueError):
                return Response(
                    {"detail": "budget_pkr must be a valid decimal number."},
                    status=status.HTTP_400_BAD_REQUEST,
                )
            if not budget_pkr.is_finite() or budget_pkr < Decimal("0"):
                return Response(
                    {"detail": "budget_pkr must be zero or greater."},
                    status=status.HTTP_400_BAD_REQUEST,
                )

        result = evaluate_outfit_budget(outfit, budget_pkr=budget_pkr)
        return Response(result, status=status.HTTP_200_OK)
